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

    // Expose camera source agar CaptureScreen bisa re-bind saat berubah. Pakai null sbg initial state.
    val cameraSource: StateFlow<String?> = appSettingsRepository.getSettings()
        .map { it.cameraSource }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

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

    // ═══════════════════════════════════════════════════════════════════════
    //  UVC CAMERA — Completely separate path, NO CameraX involvement
    // ═══════════════════════════════════════════════════════════════════════
    fun bindUvcCamera() {
        if (isCameraBinding) {
            Timber.d("UVC binding already in progress, skipping")
            return
        }
        
        viewModelScope.launch {
            isCameraBinding = true
            isCameraReady = false
            
            val settings = appSettingsRepository.getSettings().first()
            Timber.d("bindUvcCamera called, externalCameraId: ${settings.externalCameraId}")
            
            uvcCameraHelper.onCameraOpened = {
                isCameraReady = true
                _uiState.update { it.copy(error = null) }
                Timber.d("✅ UVC camera opened and ready")
            }
            uvcCameraHelper.onCameraError = { errorTxt ->
                isCameraReady = false
                _uiState.update { it.copy(error = errorTxt) }
                Timber.e("❌ UVC camera error: $errorTxt")
            }

            uvcCameraHelper.init()
            val devices = uvcCameraHelper.getConnectedDevices()
            val extId = settings.externalCameraId
            val targetDevice = devices.find { "usb_${it.deviceId}" == extId }
            
            if (targetDevice != null) {
                Timber.d("Found UVC target device: ${targetDevice.deviceName}, requesting permission...")
                uvcCameraHelper.requestPermission(targetDevice)
            } else {
                Timber.w("No UVC device found matching ID: $extId. Available: ${devices.map { it.deviceName }}")
                _uiState.update { it.copy(error = "Kamera USB tidak terdeteksi. Pastikan kabel terhubung dengan benar.") }
            }
            
            isCameraBinding = false
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  CAMERAX — Only called when NOT in UVC mode
    // ═══════════════════════════════════════════════════════════════════════
    fun bindCameraX(context: Context, lifecycleOwner: LifecycleOwner, previewView: androidx.camera.view.PreviewView) {
        if (isCameraBinding) {
            Timber.d("CameraX binding already in progress, skipping")
            return
        }
        
        viewModelScope.launch {
            isCameraBinding = true
            isCameraReady = false
            
            val settings = appSettingsRepository.getSettings().first()
            val effectiveSource = settings.cameraSource
            Timber.d("bindCameraX called with source: $effectiveSource")
            
            // Safety: jangan panggil CameraX jika UVC
            if (effectiveSource == "uvc") {
                Timber.e("bindCameraX called but source is UVC! Aborting to prevent bus conflict.")
                isCameraBinding = false
                return@launch
            }
            
            // Release UVC jika sebelumnya aktif
            uvcCameraHelper.release()
            
            val cameraSelector = when (effectiveSource) {
                "front" -> CameraSelector.DEFAULT_FRONT_CAMERA
                "external" -> CameraSelector.Builder().requireLensFacing(CameraSelector.LENS_FACING_EXTERNAL).build()
                else -> CameraSelector.DEFAULT_BACK_CAMERA
            }

            withContext(Dispatchers.Main) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                
                val timeoutJob = launch {
                    delay(10000)
                    Timber.e("Camera binding timeout after 10 seconds")
                    _uiState.update { it.copy(error = "Camera timeout. Please restart app.") }
                    isCameraBinding = false
                    isCameraReady = false
                }
                
                cameraProviderFuture.addListener({
                    timeoutJob.cancel()
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        Timber.d("CameraProvider obtained")
                        
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        
                        imageCapture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                            .setTargetRotation(android.view.Surface.ROTATION_0)
                            .setFlashMode(ImageCapture.FLASH_MODE_OFF)
                            .build()
                        
                        cameraProvider.unbindAll()
                        camera = cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageCapture)
                        
                        viewModelScope.launch {
                            delay(1500)
                            isCameraReady = true
                            Timber.d("✅ CameraX marked as ready after delay")
                        }
                        
                        _uiState.update { it.copy(error = null) }
                    } catch (e: Exception) {
                        Timber.e(e, "❌ CameraX bind failed")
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
        
        if (!isCameraReady) {
            Timber.w("Camera not ready yet, skipping capture")
            _uiState.update { it.copy(error = "Camera not ready, please wait") }
            return
        }
        
        if (camera == null && !uvcCameraHelper.isConnected) {
            Timber.e("Camera is null and UVC not connected!")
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
            // Gunakan CameraX
            val capture = imageCapture
            if (capture == null) {
                Timber.e("ImageCapture is null, camera not ready")
                _uiState.update { it.copy(error = "Camera not ready, please wait") }
                return
            }
            
            try {
                capture.takePicture(
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(image: ImageProxy) {
                            Timber.d("✅ Image captured successfully in memory")
                            try {
                                val bitmap = imageProxyToBitmap(image)
                                val outputFile = File(context.filesDir, "capture_${UUID.randomUUID()}.jpg")
                                FileOutputStream(outputFile).use { 
                                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) 
                                }
                                image.close()
                                handlePhotoCaptured(outputFile.absolutePath)
                            } catch (e: Exception) {
                                Timber.e(e, "❌ Failed to save captured image")
                                image.close()
                                _uiState.update { it.copy(error = "Failed to save: ${e.message}") }
                            }
                        }
        
                        override fun onError(exception: ImageCaptureException) {
                            Timber.e(exception, "❌ Capture failed")
                            _uiState.update { it.copy(error = "Capture failed: ${exception.message}") }
                        }
                    }
                )
            } catch (e: Exception) {
                Timber.e(e, "❌ Exception calling takePicture")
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
                val delayMs = if (currentState.captureMode == CaptureMode.VIDEO) 200L else 800L
                delay(delayMs)
                if (currentState.captureMode == CaptureMode.VIDEO) {
                    capturePhoto()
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

                imagePaths.forEach { rawPath ->
                    mediaRepository.saveMedia(
                        filePath = rawPath,
                        captureMode = mode,
                        groupId = groupId,
                        isRawCapture = true
                    )
                    mediaRepository.saveToGallery(rawPath)
                }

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

        canvas.drawColor(android.graphics.Color.WHITE)

        session.backgroundUri?.let { uri ->
            try {
                val bgBitmap = BitmapFactory.decodeFile(uri)
                if (bgBitmap != null) {
                    val scaled = Bitmap.createScaledBitmap(bgBitmap, canvas_w, canvas_h, true)
                    canvas.drawBitmap(scaled, 0f, 0f, null)
                }
            } catch (e: Exception) { Timber.e(e) }
        }

        if (session.frameOnTop) {
            drawPhotoSlots(canvas, imagePaths, session.layout.slots, session)
            drawFrame(canvas, session, canvas_w, canvas_h)
        } else {
            drawFrame(canvas, session, canvas_w, canvas_h)
            drawPhotoSlots(canvas, imagePaths, session.layout.slots, session)
        }

        val outputFile = File(context.filesDir, "collage_${UUID.randomUUID()}.jpg")
        FileOutputStream(outputFile).use { result.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        return outputFile
    }

    private fun buildGifFromCollages(imagePaths: List<String>, session: BoothSession): File {
        val outputFile = File(context.filesDir, "gif_${UUID.randomUUID()}.gif")
        try {
            val encoder = AnimatedGifEncoder()
            encoder.start(outputFile.absolutePath)
            encoder.setDelay(600)
            encoder.setRepeat(0)

            imagePaths.forEach { path ->
                val bitmap = BitmapFactory.decodeFile(path) ?: return@forEach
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

    private fun buildBoomerang(imagePaths: List<String>, session: BoothSession): File {
        val outputFile = File(context.filesDir, "boomerang_${UUID.randomUUID()}.gif")
        try {
            val encoder = AnimatedGifEncoder()
            encoder.start(outputFile.absolutePath)
            encoder.setDelay(80)
            encoder.setRepeat(0)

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

    private fun fitBitmapIntoSlot(src: Bitmap, slotW: Int, slotH: Int): Bitmap {
        val result = Bitmap.createBitmap(slotW, slotH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(android.graphics.Color.WHITE)

        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val slotRatio = slotW.toFloat() / slotH.toFloat()

        val (drawW, drawH) = if (srcRatio > slotRatio) {
            val w = slotW
            val h = (slotW / srcRatio).toInt()
            w to h
        } else {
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

    private fun cropBitmapToSlot(src: Bitmap, slotW: Int, slotH: Int): Bitmap {
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val slotRatio = slotW.toFloat() / slotH.toFloat()

        val (scaledW, scaledH) = if (srcRatio > slotRatio) {
            val h = slotH
            val w = (slotH * srcRatio).toInt()
            w to h
        } else {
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
