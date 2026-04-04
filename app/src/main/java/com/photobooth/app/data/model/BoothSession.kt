package com.photobooth.app.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

enum class CaptureMode { IMAGE, COLLAGE, ANIMATION, VIDEO }

// ── PhotoTemplate — layout foto yang bisa dipakai ulang ──────────────────────
data class PhotoTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Template Baru",
    val captureCount: Int = 4,
    val countdownSeconds: Int = 3,
    val layout: CollageLayout = CollageLayout(),
    val frameOverlay: FrameOverlay? = null,
    val backgroundUri: String? = null,
    val canvasWidth: Int = 1200,
    val canvasHeight: Int = 1800,
    val frameOnTop: Boolean = true,
)

// ── BoothSession — konfigurasi event/sesi pemotretan ─────────────────────────
data class BoothSession(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Sesi Baru",
    val clientName: String = "",
    val templateId: String? = null,       // null = pakai template default
    // Fitur yang aktif di session ini
    val enableCollage: Boolean = true,
    val enableGif: Boolean = false,
    val enableBoomerang: Boolean = false,
    val enableSinglePhoto: Boolean = false,
    // Snapshot template saat session dibuat (agar tidak berubah jika template diedit)
    val captureCount: Int = 4,
    val countdownSeconds: Int = 3,
    val layout: CollageLayout = CollageLayout(),
    val frameOverlay: FrameOverlay? = null,
    val backgroundUri: String? = null,
    val canvasWidth: Int = 1200,
    val canvasHeight: Int = 1800,
    val frameOnTop: Boolean = true,
)

// Fitur yang aktif di session, digunakan di frontpage
data class SessionFeature(
    val mode: CaptureMode,
    val label: String,
    val sessionId: String,
)

fun BoothSession.activeFeatures(): List<SessionFeature> {
    val features = mutableListOf<SessionFeature>()
    if (enableCollage) features.add(SessionFeature(CaptureMode.COLLAGE, "Collage", id))
    if (enableGif) features.add(SessionFeature(CaptureMode.ANIMATION, "GIF", id))
    if (enableBoomerang) features.add(SessionFeature(CaptureMode.VIDEO, "Boomerang", id))
    if (enableSinglePhoto) features.add(SessionFeature(CaptureMode.IMAGE, "Foto", id))
    return features
}

@Serializable
data class FrameOverlay(
    val uri: String,
    val x: Float = 0f,
    val y: Float = 0f,
    val width: Float = 1f,
    val height: Float = 1f,
    val opacity: Float = 1f,
    val isLocked: Boolean = false,
)

data class CollageLayout(
    val slots: List<PhotoSlot> = defaultFourSlots()
)

@Serializable
data class PhotoSlot(
    val id: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val rotation: Float = 0f,
    val keepAspectRatio: Boolean = true,
    val isLocked: Boolean = false,
    val captureIndex: Int = -1,
    val zIndex: Int = 0,
    val isPredefined: Boolean = false,
    val predefinedUri: String? = null,
)

fun defaultFourSlots(): List<PhotoSlot> {
    val w = 0.46f; val h = w * 4f / 3f
    return listOf(
        PhotoSlot(id = 0, x = 0.02f, y = 0.02f, width = w, height = h),
        PhotoSlot(id = 1, x = 0.52f, y = 0.02f, width = w, height = h),
        PhotoSlot(id = 2, x = 0.02f, y = 0.02f + h + 0.03f, width = w, height = h),
        PhotoSlot(id = 3, x = 0.52f, y = 0.02f + h + 0.03f, width = w, height = h),
    )
}

data class MediaItem(
    val id: String = UUID.randomUUID().toString(),
    val filePath: String,
    val thumbnailPath: String? = null,
    val captureMode: CaptureMode,
    val createdAt: Long = System.currentTimeMillis(),
    val groupId: String = "",       // ID group untuk mengelompokkan hasil + foto asli
    val isRawCapture: Boolean = false, // true = foto asli tanpa frame
)
