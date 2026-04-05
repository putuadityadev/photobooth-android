package com.photobooth.app.ui.screens.capture

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photobooth.app.data.model.*
import com.photobooth.app.data.repository.AppSettingsRepository
import com.photobooth.app.data.repository.MediaRepository
import com.photobooth.app.data.repository.SessionRepository
import com.photobooth.app.utils.AnimatedGifEncoder
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject

data class CaptureUiState(
    val session: BoothSession? = null,
    val captureMode: CaptureMode = CaptureMode.COLLAGE,
    val currentCaptureIndex: Int = 0,
    val totalCaptures: Int = 1,
    val countdown: Int = 0,
    val isCountingDown: Boolean = false,
    val capturedImages: List<String> = emptyList(),
    val isProcessing: Boolean = false,
    val resultMediaId: String? = null,
    val error: String? = null,
)

@HiltViewModel
class CaptureViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sessionRepository: SessionRepository,
    private val mediaRepository: MediaRepository,
    private val appSettingsRepository: AppSettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaptureUiState())
    val uiState: StateFlow<CaptureUiState> = _uiState.asStateFlow()

    // Expose camera source agar CaptureScreen bisa re-bind saat berubah
    val cameraSource: StateFlow<String> = appSettingsRepository.getSettings()
        .map { it.cameraSource }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "back")

    private var imageCapture: ImageCapture? = null
    private var countdownJob: Job? = null
    private var isCameraBinding = false
    private var isCameraReady = false
    private var camera: androidx.camera.core.Camera? = null

    // Helper untuk kamera UVC
    val uvcCameraHelper = com.photobooth.app.camera.UvcCameraHelper(context)

    override fun onCleared() {
        super.onCleared()
        uvcCameraHelper.release()
    }

    fun loadSession(sessionId: String, overrideMode: CaptureMode? = null) {
        viewModelScope.launch {
            val session = sessionRepository.getSessionById(sessionId)
                ?: BoothSession(id = sessionId)
            val effectiveMode = overrideMode ?: CaptureMode.COLLAGE
            val totalCaptures = when (effectiveMode) {
                CaptureMode.IMAGE -> 1
                CaptureMode.VIDEO -> 6   // boomerang = 6 foto cepat (tanpa countdown antar foto)
                CaptureMode.ANIMATION -> session.captureCount.coerceAtLeast(2) // GIF = N foto
                else -> session.captureCount
            }
            _uiState.update {
                it.copy(session = session, captureMode = effectiveMode, totalCaptures = totalCaptures)
            }
        }
    }

    fun bindCamera(context: Context, lifecycleOwner: LifecycleOwner, previewView: androidx.camera.view.PreviewView) {
        if (isCameraBinding) {
            Timber.d("Camera binding already in progress, skipping")
            return
        }
        
        viewModelScope.launch {
            isCameraBinding = true
            isCameraReady = false
            
            // Force unbind all cameras first to clear any stuck state
            withContext(Dispatchers.Main) {
                try {
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    val cameraProvider = cameraProviderFuture.get()
                    cameraProvider.unbindAll()
                    Timber.d("Force unbind all cameras before binding")
                    delay(500) // Wait for unbind to complete
                } catch (e: Exception) {
                    Timber.e(e, "Error during force unbind")
                }
            }
            
            val settings = appSettingsRepository.getSettings().first()
            Timber.d("bindCamera called with source: ${settings.cameraSource}")
            
            // Force front camera if UVC not available (photobooth needs selfie camera)
            val effectiveSource = if (settings.cameraSource == "uvc" && !uvcCameraHelper.isConnected) {
                Timber.w("UVC not available, fallback to front camera")
                "front"
            } else {
                settings.cameraSource
            }
            
            if (effectiveSource == "uvc") {
                // Gunakan UVC Camera
                withContext(Dispatchers.Main) {
                    try {
                        ProcessCameraProvider.getInstance(context).get().unbindAll()
                    } catch (e: Exception) { Timber.e(e) }
                }
                
                uvcCameraHelper.init()
                val devices = uvcCameraHelper.getConnectedDevices()
                val extId = settings.externalCameraId
                val targetDevice = devices.find { "usb_${it.deviceId}" == extId }
                
                if (targetDevice != null) {
                    val usbManager = context.getSystemService(Context.USB_SERVICE) as android.hardware.usb.UsbManager
                    if (!usbManager.hasPermission(targetDevice)) {
                         Timber.w("Membutuhkan UVC permission. Harap cabut lalu colok kembali kamera.")
                         _uiState.update { it.copy(error = "Kamera USB perlu diizinkan (cabut & colok kabel lagi)") }
                    }
                } else {
                    _uiState.update { it.copy(error = "Kamera USB tidak terdeteksi. Pastikan kabel terhubung dengan benar.") }
                }

            } else {
                // Gunakan CameraX
                uvcCameraHelper.release()
                
                val cameraSelector = when (effectiveSource) {
                    "front" -> CameraSelector.DEFAULT_FRONT_CAMERA
                    "external" -> CameraSelector.Builder().requireLensFacing(CameraSelector.LENS_FACING_EXTERNAL).build()
                    else -> CameraSelector.DEFAULT_BACK_CAMERA
                }

                withContext(Dispatchers.Main) {
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    
                    // Add timeout handling
                    val timeoutJob = launch {
                        delay(10000) // 10 second timeout
                        Timber.e("Camera binding timeout after 10 seconds")
                        _uiState.update { it.copy(error = "Camera timeout. Please restart app.") }
                        isCameraBinding = false
                        isCameraReady = false
                    }
                    
                    cameraProviderFuture.addListener({
                        timeoutJob.cancel() // Cancel timeout if successful
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            Timber.d("CameraProvider obtained")
                            
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            Timber.d("Preview created and surface provider set")
                            
                            imageCapture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                                .setTargetRotation(android.view.Surface.ROTATION_0)
                                .setFlashMode(ImageCapture.FLASH_MODE_OFF)
                                .build()
                            Timber.d("ImageCapture created: $imageCapture")
                            
                            cameraProvider.unbindAll()
                            Timber.d("Unbinding all previous cameras")
                            
                            camera = cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageCapture)
                            Timber.d("Camera bound to lifecycle")
                            
                            // Wait for camera to be fully initialized
                            viewModelScope.launch {
                                delay(1500) // Give camera more time to initialize
                                isCameraReady = true
                                Timber.d("✅ Camera marked as ready after delay")
                            }
                            
                            Timber.d("Camera bound successfully: $effectiveSource")
                            _uiState.update { it.copy(error = null) }
                        } catch (e: Exception) {
                            Timber.e(e, "❌ Camera bind failed")
                            _uiState.update { it.copy(error = "Camera failed: ${e.message}") }
                            isCameraReady = false
                            imageCapture = null
                        } finally {
                            isCameraBinding = false
                        }
                    }, ContextCompat.getMainExecutor(context))
                }
            }
        }
    }

    fun startCountdown() {
        val session = _uiState.value.session ?: return
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(isCountingDown = true, countdown = session.countdownSeconds) }
            for (i in session.countdownSeconds downTo 1) {
                _uiState.update { it.copy(countdown = i) }
                delay(1000)
            }
            _uiState.update { it.copy(countdown = 0, isCountingDown = false) }
            capturePhoto()
        }
    }

    private fun capturePhoto() {
        Timber.d("capturePhoto called, isCameraReady=$isCameraReady")
        Timber.d("Camera instance: $camera")
        Timber.d("ImageCapture instance: $imageCapture")
        
        if (!isCameraReady) {
            Timber.w("Camera not ready yet, skipping capture")
            _uiState.update { it.copy(error = "Camera not ready, please wait") }
            return
        }
        
        if (camera == null) {
            Timber.e("Camera is null!")
            _uiState.update { it.copy(error = "Camera not initialized") }
            return
        }

        if (uvcCameraHelper.isConnected) {
            // Gunakan kamera external (UVC)
            val outputFile = File(context.filesDir, "capture_${UUID.randomUUID()}.jpg")
            uvcCameraHelper.captureFrame { bitmap ->
                if (bitmap != null) {
                    try {
                        FileOutputStream(outputFile).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
                        handlePhotoCaptured(outputFile.absolutePath)
                    } catch (e: Exception) {
                        Timber.e(e, "UVC save failed")
                        _uiState.update { it.copy(error = "Capture failed: ${e.message}") }
                    }
                } else {
                    _uiState.update { it.copy(error = "Gagal mengambil gambar dari kamera eksternal") }
                }
            }
        } else {
            // Gunakan CameraX - capture to memory instead of file
            val capture = imageCapture
            if (capture == null) {
                Timber.e("ImageCapture is null, camera not ready")
                _uiState.update { it.copy(error = "Camera not ready, please wait") }
                return
            }
            
            Timber.d("Taking picture with CameraX (in-memory capture)")
            Timber.d("CameraX version: ${androidx.camera.core.CameraX::class.java.`package`?.implementationVersion}")
            
            try {
                Timber.d("About to call takePicture (in-memory)...")
                capture.takePicture(
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(image: ImageProxy) {
                            Timber.d("✅ Image captured successfully in memory")
                            try {
                                // Convert ImageProxy to Bitmap and save to file
                                val bitmap = imageProxyToBitmap(image)
                                val outputFile = File(context.filesDir, "capture_${UUID.randomUUID()}.jpg")
                                FileOutputStream(outputFile).use { 
                                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) 
                                }
                                Timber.d("✅ Image saved to file: ${outputFile.absolutePath}, size: ${outputFile.length()}")
                                image.close()
                                handlePhotoCaptured(outputFile.absolutePath)
                            } catch (e: Exception) {
                                Timber.e(e, "❌ Failed to save captured image")
                                image.close()
                                _uiState.update { it.copy(error = "Failed to save: ${e.message}") }
                            }
                        }
        
                        override fun onError(exception: ImageCaptureException) {
                            Timber.e(exception, "❌ Capture failed with error code: ${exception.imageCaptureError}")
                            Timber.e("Error message: ${exception.message}")
                            Timber.e("Error cause: ${exception.cause}")
                            _uiState.update { it.copy(error = "Capture failed: ${exception.message}") }
                        }
                    }
                )
                Timber.d("takePicture() method returned successfully (async operation started)")
            } catch (e: Exception) {
                Timber.e(e, "❌ Exception calling takePicture")
                Timber.e("Exception type: ${e.javaClass.simpleName}")
                Timber.e("Exception message: ${e.message}")
                Timber.e("Exception cause: ${e.cause}")
                e.printStackTrace()
                _uiState.update { it.copy(error = "Capture exception: ${e.message}") }
            }
        }
    }
    
    private fun imageProxyToBitmap(image: ImageProxy): Bitmap {
        val buffer = image.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    private fun handlePhotoCaptured(path: String) {
        val currentState = _uiState.value
        val newCaptured = currentState.capturedImages + path
        val nextIndex = currentState.currentCaptureIndex + 1

        if (nextIndex >= currentState.totalCaptures) {
            _uiState.update { it.copy(capturedImages = newCaptured, isProcessing = true) }
            viewModelScope.launch { processAndSave(newCaptured) }
        } else {
            _uiState.update {
                it.copy(capturedImages = newCaptured, currentCaptureIndex = nextIndex)
            }
            viewModelScope.launch {
                // Boomerang: burst tanpa countdown, langsung foto berikutnya
                // GIF dan Collage: countdown normal
                val delayMs = if (currentState.captureMode == CaptureMode.VIDEO) 200L else 800L
                delay(delayMs)
                if (currentState.captureMode == CaptureMode.VIDEO) {
                    capturePhoto() // burst langsung
                } else {
                    startCountdown()
                }
            }
        }
    }

    private suspend fun processAndSave(imagePaths: List<String>) {
        withContext(Dispatchers.IO) {
            try {
                val session = _uiState.value.session ?: return@withContext
                val mode = _uiState.value.captureMode
                val groupId = UUID.randomUUID().toString()

                // Simpan foto asli (raw) ke group
                imagePaths.forEach { rawPath ->
                    mediaRepository.saveMedia(
                        filePath = rawPath,
                        captureMode = mode,
                        groupId = groupId,
                        isRawCapture = true
                    )
                    // Langsung dikirim ke Gallery HP
                    mediaRepository.saveToGallery(rawPath)
                }

                // Buat dan simpan hasil akhir (dengan frame)
                val resultFile = when (mode) {
                    CaptureMode.COLLAGE -> buildCollage(imagePaths, session)
                    CaptureMode.ANIMATION -> buildGifFromCollages(imagePaths, session)
                    CaptureMode.VIDEO -> buildBoomerang(imagePaths, session)
                    CaptureMode.IMAGE -> File(imagePaths.first())
                }
                val mediaId = mediaRepository.saveMedia(
                    filePath = resultFile.absolutePath,
                    captureMode = mode,
                    groupId = groupId,
                    isRawCapture = false
                )
                
                // Simpan hasil akhir ke Gallery HP
                mediaRepository.saveToGallery(resultFile.absolutePath)
                _uiState.update { it.copy(isProcessing = false, resultMediaId = mediaId) }
            } catch (e: Exception) {
                Timber.e(e, "Processing failed")
                _uiState.update { it.copy(isProcessing = false, error = "Processing failed: ${e.message}") }
            }
        }
    }

    private fun buildCollage(imagePaths: List<String>, session: BoothSession): File {
        val canvas_w = session.canvasWidth
        val canvas_h = session.canvasHeight
        val result = Bitmap.createBitmap(canvas_w, canvas_h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        // Background
        canvas.drawColor(android.graphics.Color.WHITE)

        // Background image jika ada
        session.backgroundUri?.let { uri ->
            try {
                val bgBitmap = BitmapFactory.decodeFile(uri)
                if (bgBitmap != null) {
                    val scaled = Bitmap.createScaledBitmap(bgBitmap, canvas_w, canvas_h, true)
                    canvas.drawBitmap(scaled, 0f, 0f, null)
                }
            } catch (e: Exception) { Timber.e(e) }
        }

        // Render sesuai urutan layer — frameOnTop menentukan apakah frame di atas atau bawah foto
        if (session.frameOnTop) {
            // Foto dulu, frame di atas
            drawPhotoSlots(canvas, imagePaths, session.layout.slots, session)
            drawFrame(canvas, session, canvas_w, canvas_h)
        } else {
            // Frame dulu, foto di atas
            drawFrame(canvas, session, canvas_w, canvas_h)
            drawPhotoSlots(canvas, imagePaths, session.layout.slots, session)
        }

        val outputFile = File(context.filesDir, "collage_${UUID.randomUUID()}.jpg")
        FileOutputStream(outputFile).use { result.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        return outputFile
    }

    /**
     * GIF sederhana — setiap foto asli langsung jadi frame GIF (tanpa template/frame).
     * Hasilnya adalah slideshow GIF dari foto-foto yang diambil.
     */
    private fun buildGifFromCollages(imagePaths: List<String>, session: BoothSession): File {
        val outputFile = File(context.filesDir, "gif_${UUID.randomUUID()}.gif")
        try {
            val encoder = AnimatedGifEncoder()
            encoder.start(outputFile.absolutePath)
            encoder.setDelay(600) // 600ms per frame
            encoder.setRepeat(0)  // loop forever

            imagePaths.forEach { path ->
                val bitmap = BitmapFactory.decodeFile(path) ?: return@forEach
                // Scale ke ukuran yang wajar untuk GIF
                val maxSize = 720
                val scale = minOf(maxSize.toFloat() / bitmap.width, maxSize.toFloat() / bitmap.height, 1f)
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
                } else bitmap
                encoder.addFrame(scaled)
            }
            encoder.finish()
        } catch (e: Exception) {
            Timber.e(e, "GIF build failed, fallback to first photo")
            return File(imagePaths.first())
        }
        return outputFile
    }

    /**
     * Boomerang — buat GIF dari foto burst yang diputar maju lalu mundur.
     * Hasilnya adalah GIF yang loop bolak-balik.
     */
    private fun buildBoomerang(imagePaths: List<String>, session: BoothSession): File {
        val outputFile = File(context.filesDir, "boomerang_${UUID.randomUUID()}.gif")
        try {
            val encoder = AnimatedGifEncoder()
            encoder.start(outputFile.absolutePath)
            encoder.setDelay(80) // 80ms per frame = ~12fps, cepat seperti boomerang
            encoder.setRepeat(0)

            // Maju: frame 1,2,3,4,5,6
            // Mundur: frame 5,4,3,2 (tidak repeat ujung)
            val forwardFrames = imagePaths
            val reverseFrames = imagePaths.dropLast(1).drop(1).reversed()
            val allFrames = forwardFrames + reverseFrames

            val maxSize = 480
            allFrames.forEach { path ->
                val bitmap = BitmapFactory.decodeFile(path) ?: return@forEach
                val scale = minOf(maxSize.toFloat() / bitmap.width, maxSize.toFloat() / bitmap.height, 1f)
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
                } else bitmap
                encoder.addFrame(scaled)
            }
            encoder.finish()
        } catch (e: Exception) {
            Timber.e(e, "Boomerang build failed")
            return File(imagePaths.first())
        }
        return outputFile
    }

    // Helper: render collage ke Bitmap (tanpa simpan ke file)
    private fun buildCollageBitmap(imagePaths: List<String>, session: BoothSession): Bitmap {
        val canvas_w = session.canvasWidth
        val canvas_h = session.canvasHeight
        val result = Bitmap.createBitmap(canvas_w, canvas_h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(android.graphics.Color.WHITE)
        if (session.frameOnTop) {
            drawPhotoSlots(canvas, imagePaths, session.layout.slots, session)
            drawFrame(canvas, session, canvas_w, canvas_h)
        } else {
            drawFrame(canvas, session, canvas_w, canvas_h)
            drawPhotoSlots(canvas, imagePaths, session.layout.slots, session)
        }
        return result
    }

    private fun drawPhotoSlots(canvas: Canvas, imagePaths: List<String>, slots: List<PhotoSlot>, session: BoothSession) {
        val canvas_w = session.canvasWidth
        val canvas_h = session.canvasHeight
        val allSlots = session.layout.slots
        slots.forEach { slot ->
            val slotOrder = allSlots.indexOf(slot)
            val photoIndex = if (slot.captureIndex >= 0) slot.captureIndex else slotOrder
            val path = imagePaths.getOrNull(photoIndex) ?: return@forEach
            val bitmap = BitmapFactory.decodeFile(path) ?: return@forEach
            val slotX = (slot.x * canvas_w).toInt()
            val slotY = (slot.y * canvas_h).toInt()
            val slotW = (slot.width * canvas_w).toInt()
            val slotH = (slot.height * canvas_h).toInt()
            val prepared = cropBitmapToSlot(bitmap, slotW, slotH)
            if (slot.rotation != 0f) {
                val matrix = Matrix().apply { postRotate(slot.rotation, prepared.width / 2f, prepared.height / 2f) }
                canvas.drawBitmap(Bitmap.createBitmap(prepared, 0, 0, prepared.width, prepared.height, matrix, true), slotX.toFloat(), slotY.toFloat(), null)
            } else {
                canvas.drawBitmap(prepared, slotX.toFloat(), slotY.toFloat(), null)
            }
        }
    }

    private fun drawFrame(canvas: Canvas, session: BoothSession, canvas_w: Int, canvas_h: Int) {
        session.frameOverlay?.let { frame ->
            try {
                val frameBitmap = if (frame.uri.startsWith("content://")) {
                    context.contentResolver.openInputStream(android.net.Uri.parse(frame.uri))?.use { BitmapFactory.decodeStream(it) }
                } else {
                    BitmapFactory.decodeFile(frame.uri)
                }
                if (frameBitmap != null) {
                    val fx = (frame.x * canvas_w).toInt()
                    val fy = (frame.y * canvas_h).toInt()
                    val fw = (frame.width * canvas_w).toInt().coerceAtLeast(1)
                    val fh = (frame.height * canvas_h).toInt().coerceAtLeast(1)
                    val scaled = Bitmap.createScaledBitmap(frameBitmap, fw, fh, true)
                    val paint = android.graphics.Paint().apply { alpha = (frame.opacity * 255).toInt() }
                    canvas.drawBitmap(scaled, fx.toFloat(), fy.toFloat(), paint)
                }
            } catch (e: Exception) { Timber.e(e) }
        }
    }

    /**
     * Fit bitmap ke dalam slot dengan mempertahankan aspect ratio asli foto (3:2).
     * Sisa area diisi putih (letterbox). Tidak ada stretch.
     */
    private fun fitBitmapIntoSlot(src: Bitmap, slotW: Int, slotH: Int): Bitmap {
        val result = Bitmap.createBitmap(slotW, slotH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(android.graphics.Color.WHITE)

        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val slotRatio = slotW.toFloat() / slotH.toFloat()

        val (drawW, drawH) = if (srcRatio > slotRatio) {
            // Foto lebih lebar dari slot — fit by width
            val w = slotW
            val h = (slotW / srcRatio).toInt()
            w to h
        } else {
            // Foto lebih tinggi dari slot — fit by height
            val h = slotH
            val w = (slotH * srcRatio).toInt()
            w to h
        }

        val offsetX = (slotW - drawW) / 2f
        val offsetY = (slotH - drawH) / 2f
        val scaled = Bitmap.createScaledBitmap(src, drawW, drawH, true)
        canvas.drawBitmap(scaled, offsetX, offsetY, null)
        return result
    }

    /**
     * Crop bitmap agar mengisi penuh slot tanpa stretch.
     * Bagian yang keluar dari slot dipotong (center crop).
     */
    private fun cropBitmapToSlot(src: Bitmap, slotW: Int, slotH: Int): Bitmap {
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val slotRatio = slotW.toFloat() / slotH.toFloat()

        val (scaledW, scaledH) = if (srcRatio > slotRatio) {
            // Foto lebih lebar — scale by height, crop width
            val h = slotH
            val w = (slotH * srcRatio).toInt()
            w to h
        } else {
            // Foto lebih tinggi — scale by width, crop height
            val w = slotW
            val h = (slotW / srcRatio).toInt()
            w to h
        }

        val scaled = Bitmap.createScaledBitmap(src, scaledW, scaledH, true)
        val cropX = ((scaledW - slotW) / 2).coerceAtLeast(0)
        val cropY = ((scaledH - slotH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(scaled, cropX, cropY, slotW, slotH)
    }
}
