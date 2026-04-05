package com.photobooth.app.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.TextureView
import com.serenegiant.usb.USBMonitor
import com.serenegiant.usb.UVCCamera
import timber.log.Timber
import java.nio.ByteBuffer

/**
 * Helper untuk kamera UVC eksternal via USB OTG.
 *
 * PENTING: Jangan pernah memanggil ProcessCameraProvider atau CameraX API
 * di manapun saat menggunakan helper ini.
 */
class UvcCameraHelper(private val context: Context) {

    companion object {
        const val DEFAULT_PREVIEW_WIDTH = 1280
        const val DEFAULT_PREVIEW_HEIGHT = 720
    }

    private var usbMonitor: USBMonitor? = null
    private var uvcCamera: UVCCamera? = null
    private var surfaceTexture: SurfaceTexture? = null
    private var previewSurface: Surface? = null
    private var currentPreviewWidth = DEFAULT_PREVIEW_WIDTH
    private var currentPreviewHeight = DEFAULT_PREVIEW_HEIGHT
    private val mainHandler = Handler(Looper.getMainLooper())

    // Target device yang ingin dibuka
    private var targetDeviceId: Int = -1

    // TextureView reference untuk capture via getBitmap()
    private var captureTextureView: TextureView? = null

    // Callback
    var onDeviceConnected: ((UsbDevice) -> Unit)? = null
    var onDeviceDisconnected: ((UsbDevice) -> Unit)? = null
    var onCameraOpened: (() -> Unit)? = null
    var onCameraError: ((String) -> Unit)? = null

    val isConnected: Boolean get() = uvcCamera != null

    private val deviceConnectListener = object : USBMonitor.OnDeviceConnectListener {
        override fun onAttach(device: UsbDevice?) {
            device ?: return
            Timber.d("UVC device attached: ${device.deviceName} (VID=0x${String.format("%04X", device.vendorId)}, PID=0x${String.format("%04X", device.productId)}, deviceId=${device.deviceId})")
            onDeviceConnected?.invoke(device)
        }

        override fun onDetach(device: UsbDevice?) {
            device ?: return
            Timber.d("UVC device detached: ${device.deviceName}")
            onDeviceDisconnected?.invoke(device)
            if (device.deviceId == targetDeviceId) {
                closeCamera()
            }
        }

        override fun onConnect(
            device: UsbDevice?,
            ctrlBlock: USBMonitor.UsbControlBlock?,
            createNew: Boolean
        ) {
            device ?: return
            val devId = device.deviceId
            Timber.d("UVC onConnect: device=${device.deviceName}, deviceId=$devId, targetDeviceId=$targetDeviceId, VID=0x${String.format("%04X", device.vendorId)}, PID=0x${String.format("%04X", device.productId)}")

            // KRITIS: Hanya buka kamera jika ini adalah device target
            if (targetDeviceId != -1 && devId != targetDeviceId) {
                Timber.w("Ignoring onConnect for non-target device $devId (target=$targetDeviceId)")
                return
            }

            Timber.d("✅ Target device match! Opening UVC camera...")
            openCamera(ctrlBlock)
        }

        override fun onDisconnect(device: UsbDevice?, ctrlBlock: USBMonitor.UsbControlBlock?) {
            Timber.d("UVC device disconnected")
            closeCamera()
        }

        override fun onCancel(device: UsbDevice?) {
            Timber.d("UVC permission cancelled for ${device?.deviceName}")
            onCameraError?.invoke("USB permission ditolak oleh pengguna")
        }
    }

    fun init() {
        usbMonitor = USBMonitor(context, deviceConnectListener)
        usbMonitor?.register()
        Timber.d("UvcCameraHelper initialized")
    }

    fun release() {
        closeCamera()
        targetDeviceId = -1
        captureTextureView = null
        usbMonitor?.unregister()
        usbMonitor?.destroy()
        usbMonitor = null
    }

    fun requestPermission(device: UsbDevice) {
        targetDeviceId = device.deviceId
        Timber.d("Requesting permission for target device: ${device.deviceName} (id=${device.deviceId})")
        usbMonitor?.requestPermission(device)
    }

    /**
     * Set TextureView untuk preview DAN capture.
     * TextureView.getBitmap() digunakan untuk capture yang stabil.
     */
    fun setPreviewSurface(texture: SurfaceTexture, width: Int, height: Int, textureView: TextureView? = null) {
        surfaceTexture = texture
        captureTextureView = textureView
        previewSurface?.release()
        previewSurface = Surface(texture)

        uvcCamera?.let { camera ->
            startPreview(camera)
        }
    }

    private fun openCamera(ctrlBlock: USBMonitor.UsbControlBlock?) {
        ctrlBlock ?: return
        try {
            Timber.d("openCamera: Creating UVCCamera instance...")
            val camera = UVCCamera()
            camera.open(ctrlBlock)
            Timber.d("openCamera: camera.open() SUCCESS!")

            // Try multiple resolutions & formats
            var previewSet = false

            // Try MJPEG first (preferred for Sony)
            val resolutions = listOf(
                intArrayOf(1920, 1080),
                intArrayOf(1280, 720),
                intArrayOf(640, 480)
            )
            for (res in resolutions) {
                if (previewSet) break
                try {
                    camera.setPreviewSize(res[0], res[1], UVCCamera.FRAME_FORMAT_MJPEG)
                    currentPreviewWidth = res[0]
                    currentPreviewHeight = res[1]
                    previewSet = true
                    Timber.d("openCamera: Preview set to MJPEG ${res[0]}x${res[1]}")
                } catch (e: Exception) {
                    Timber.w("MJPEG ${res[0]}x${res[1]} not supported, trying next...")
                }
            }
            // Fallback: YUYV
            if (!previewSet) {
                for (res in resolutions) {
                    if (previewSet) break
                    try {
                        camera.setPreviewSize(res[0], res[1], UVCCamera.FRAME_FORMAT_YUYV)
                        currentPreviewWidth = res[0]
                        currentPreviewHeight = res[1]
                        previewSet = true
                        Timber.d("openCamera: Preview set to YUYV ${res[0]}x${res[1]}")
                    } catch (e: Exception) {
                        Timber.w("YUYV ${res[0]}x${res[1]} not supported, trying next...")
                    }
                }
            }

            if (!previewSet) {
                Timber.e("Failed to set any preview size!")
                camera.destroy()
                mainHandler.post { onCameraError?.invoke("Kamera tidak mendukung resolusi yang tersedia. Pastikan mode USB Streaming aktif.") }
                return
            }

            uvcCamera = camera

            // Start preview jika surface sudah siap
            if (previewSurface != null) {
                startPreview(camera)
            }

            mainHandler.post { onCameraOpened?.invoke() }
            Timber.d("✅ UVC camera opened successfully at ${currentPreviewWidth}x${currentPreviewHeight}!")
        } catch (e: Exception) {
            Timber.e(e, "Failed to open UVC camera")
            val msg = if (e.message?.contains("-50") == true) {
                "Kamera gagal dibuka (error -50). Pastikan mode USB Streaming aktif di kamera Sony, bukan PC Remote."
            } else {
                "Gagal membuka kamera: ${e.message}"
            }
            mainHandler.post { onCameraError?.invoke(msg) }
        }
    }

    private fun startPreview(camera: UVCCamera) {
        try {
            val surface = previewSurface ?: return
            camera.setPreviewDisplay(surface)
            camera.startPreview()
            Timber.d("UVC preview started ${currentPreviewWidth}x${currentPreviewHeight}")
        } catch (e: Exception) {
            Timber.e(e, "Failed to start UVC preview")
        }
    }

    /**
     * Capture menggunakan TextureView.getBitmap() — cara paling stabil.
     * Tidak mengganggu preview stream karena tidak menyentuh frame callback.
     */
    fun captureFrame(onCapture: (Bitmap?) -> Unit) {
        val tv = captureTextureView
        if (tv != null && tv.isAvailable) {
            try {
                val bitmap = tv.getBitmap()
                if (bitmap != null) {
                    Timber.d("✅ Frame captured via TextureView.getBitmap(): ${bitmap.width}x${bitmap.height}")
                    onCapture(bitmap)
                } else {
                    Timber.e("TextureView.getBitmap() returned null")
                    onCapture(null)
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to capture via TextureView")
                onCapture(null)
            }
        } else {
            Timber.e("No TextureView available for capture (tv=${tv != null}, available=${tv?.isAvailable})")
            onCapture(null)
        }
    }

    private fun closeCamera() {
        try {
            uvcCamera?.stopPreview()
            uvcCamera?.close()
            uvcCamera?.destroy()
            uvcCamera = null
            previewSurface?.release()
            previewSurface = null
        } catch (e: Exception) {
            Timber.e(e, "Error closing UVC camera")
        }
    }

    fun getConnectedDevices(): List<UsbDevice> {
        return try {
            val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
            usbManager.deviceList.values.toList()
        } catch (e: Exception) {
            Timber.e(e, "Failed to get connected devices")
            emptyList()
        }
    }

    /**
     * Filter hanya device yang kemungkinan kamera UVC.
     * Class 14 (0x0E) = Video, Class 239 (0xEF) = Miscellaneous (composite device),
     * atau interface class 0x0E.
     */
    fun getUvcDevices(): List<UsbDevice> {
        return getConnectedDevices().filter { device ->
            if (device.deviceClass == 0x0E) return@filter true
            // Composite device (class 0xEF or 0x00) — check interfaces
            for (i in 0 until device.interfaceCount) {
                if (device.getInterface(i).interfaceClass == 0x0E) return@filter true
            }
            false
        }
    }
}
