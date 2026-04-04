package com.photobooth.app.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.hardware.usb.UsbDevice
import android.view.Surface
import com.serenegiant.usb.USBMonitor
import com.serenegiant.usb.UVCCamera
import timber.log.Timber
import java.util.concurrent.LinkedBlockingQueue

/**
 * Helper untuk kamera UVC eksternal via USB OTG.
 * Menggunakan library lancewoo/AndroidUSBCamera (fork dari saki4510t/UVCCamera).
 *
 * Cara pakai Sony ZV-E10:
 * 1. Di kamera: MENU → Camera Settings2 → USB Streaming
 * 2. Sambungkan USB-C ke HP
 * 3. Izinkan akses USB saat dialog muncul
 * 4. Pilih "Kamera Eksternal" di Settings app
 */
class UvcCameraHelper(private val context: Context) {

    private var usbMonitor: USBMonitor? = null
    private var uvcCamera: UVCCamera? = null
    private var surfaceTexture: SurfaceTexture? = null
    private var previewSurface: Surface? = null

    // Callback
    var onDeviceConnected: ((UsbDevice) -> Unit)? = null
    var onDeviceDisconnected: ((UsbDevice) -> Unit)? = null
    var onCameraOpened: (() -> Unit)? = null
    var onCameraError: ((String) -> Unit)? = null

    // Frame queue untuk capture
    private val frameQueue = LinkedBlockingQueue<Bitmap>(3)

    val isConnected: Boolean get() = uvcCamera != null

    private val deviceConnectListener = object : USBMonitor.OnDeviceConnectListener {
        override fun onAttach(device: UsbDevice?) {
            device ?: return
            Timber.d("UVC device attached: ${device.deviceName}")
            onDeviceConnected?.invoke(device)
            // Auto-request permission
            usbMonitor?.requestPermission(device)
        }

        override fun onDetach(device: UsbDevice?) {
            device ?: return
            Timber.d("UVC device detached: ${device.deviceName}")
            onDeviceDisconnected?.invoke(device)
            closeCamera()
        }

        override fun onConnect(
            device: UsbDevice?,
            ctrlBlock: USBMonitor.UsbControlBlock?,
            createNew: Boolean
        ) {
            Timber.d("UVC device connected, opening camera...")
            openCamera(ctrlBlock)
        }

        override fun onDisconnect(device: UsbDevice?, ctrlBlock: USBMonitor.UsbControlBlock?) {
            Timber.d("UVC device disconnected")
            closeCamera()
        }

        override fun onCancel(device: UsbDevice?) {
            Timber.d("UVC permission cancelled")
        }
    }

    fun init() {
        usbMonitor = USBMonitor(context, deviceConnectListener)
        usbMonitor?.register()
        Timber.d("UvcCameraHelper initialized")
    }

    fun release() {
        closeCamera()
        usbMonitor?.unregister()
        usbMonitor?.destroy()
        usbMonitor = null
    }

    /**
     * Set SurfaceTexture untuk preview.
     * Panggil ini sebelum kamera terhubung, atau setelah kamera terhubung.
     */
    fun setPreviewSurface(texture: SurfaceTexture, width: Int = 1920, height: Int = 1080) {
        surfaceTexture = texture
        previewSurface?.release()
        previewSurface = Surface(texture)

        // Jika kamera sudah terbuka, langsung start preview
        uvcCamera?.let { camera ->
            startPreview(camera, width, height)
        }
    }

    private fun openCamera(ctrlBlock: USBMonitor.UsbControlBlock?) {
        ctrlBlock ?: return
        try {
            val camera = UVCCamera()
            camera.open(ctrlBlock)

            // Set format — Sony ZV-E10 support MJPEG
            try {
                camera.setPreviewSize(
                    UVCCamera.DEFAULT_PREVIEW_WIDTH,
                    UVCCamera.DEFAULT_PREVIEW_HEIGHT,
                    UVCCamera.FRAME_FORMAT_MJPEG
                )
            } catch (e: Exception) {
                // Fallback ke YUV
                try {
                    camera.setPreviewSize(
                        UVCCamera.DEFAULT_PREVIEW_WIDTH,
                        UVCCamera.DEFAULT_PREVIEW_HEIGHT,
                        UVCCamera.FRAME_FORMAT_YUYV
                    )
                } catch (e2: Exception) {
                    Timber.e(e2, "Failed to set preview size")
                    camera.destroy()
                    onCameraError?.invoke("Cannot set preview format")
                    return
                }
            }

            uvcCamera = camera

            // Start preview jika surface sudah siap
            previewSurface?.let { surface ->
                startPreview(camera, UVCCamera.DEFAULT_PREVIEW_WIDTH, UVCCamera.DEFAULT_PREVIEW_HEIGHT)
            }

            onCameraOpened?.invoke()
            Timber.d("UVC camera opened successfully")
        } catch (e: Exception) {
            Timber.e(e, "Failed to open UVC camera")
            onCameraError?.invoke("Failed to open camera: ${e.message}")
        }
    }

    private fun startPreview(camera: UVCCamera, width: Int, height: Int) {
        try {
            val surface = previewSurface ?: return
            camera.setPreviewDisplay(surface)
            camera.startPreview()
            Timber.d("UVC preview started ${width}x${height}")
        } catch (e: Exception) {
            Timber.e(e, "Failed to start UVC preview")
        }
    }

    /**
     * Capture satu frame sebagai Bitmap resolusi penuh.
     * Callback dipanggil di background thread.
     */
    fun captureFrame(onCapture: (Bitmap?) -> Unit) {
        val camera = uvcCamera
        if (camera == null) {
            onCapture(null)
            return
        }

        try {
            // Ambil frame dari kamera
            camera.setFrameCallback({ frame, width, height ->
                try {
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.copyPixelsFromBuffer(frame)
                    onCapture(bitmap)
                } catch (e: Exception) {
                    Timber.e(e, "Failed to create bitmap from frame")
                    onCapture(null)
                }
                // Remove callback setelah 1 frame
                camera.setFrameCallback(null, UVCCamera.PIXEL_FORMAT_RGBX)
            }, UVCCamera.PIXEL_FORMAT_RGBX)
        } catch (e: Exception) {
            Timber.e(e, "Failed to capture frame")
            onCapture(null)
        }
    }

    private fun closeCamera() {
        try {
            uvcCamera?.stopPreview()
            uvcCamera?.destroy()
            uvcCamera = null
            previewSurface?.release()
            previewSurface = null
        } catch (e: Exception) {
            Timber.e(e, "Error closing UVC camera")
        }
    }

    fun getConnectedDevices(): List<UsbDevice> {
        return usbMonitor?.deviceList?.values?.toList() ?: emptyList()
    }
}
