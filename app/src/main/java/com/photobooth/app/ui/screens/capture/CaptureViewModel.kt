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
        viewModelScope.launch {
            val settings = appSettingsRepository.getSettings().first()
            Timber.d("bindCamera called with source: ${settings.cameraSource}")
            val cameraSelector = when (settings.cameraSource) {
                "front" -> CameraSelector.DEFAULT_FRONT_CAMERA
                "external" -> {
                    if (settings.externalCameraId.isNotBlank()) {
                        try {
                            CameraSelector.Builder()
                                .addCameraFilter { cameraInfoList ->
                                    cameraInfoList.filter { cameraInfo ->
                                        try {
                                            val camera2Info = androidx.camera.camera2.interop.Camera2CameraInfo.from(cameraInfo)
                                            camera2Info.cameraId == settings.externalCameraId
                                        } catch (e: Exception) { false }
                                    }.ifEmpty { cameraInfoList }
                                }
                                .build()
                        } catch (e: Exception) {
                            Timber.w("External camera not found, fallback to back camera")
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                }
                else -> CameraSelector.DEFAULT_BACK_CAMERA
            }

            withContext(Dispatchers.Main) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .build()
                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageCapture)
                        Timber.d("Camera bound: ${settings.cameraSource}")
                    } catch (e: Exception) {
                        Timber.e(e, "Camera bind failed, trying back camera")
                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
                        } catch (e2: Exception) {
                            _uiState.update { it.copy(error = "Camera failed: ${e2.message}") }
                        }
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
        val capture = imageCapture ?: return
        val outputFile = File(context.filesDir, "capture_${UUID.randomUUID()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()

        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val currentState = _uiState.value
                    val newCaptured = currentState.capturedImages + outputFile.absolutePath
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

                override fun onError(exception: ImageCaptureException) {
                    Timber.e(exception, "Capture failed")
                    _uiState.update { it.copy(error = "Capture failed: ${exception.message}") }
                }
            }
        )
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
