package com.photobooth.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey val id: String,
    val filePath: String,
    val thumbnailPath: String?,
    val captureMode: String,
    val createdAt: Long,
    val groupId: String = "",
    val isRawCapture: Int = 0,
)

@Entity(tableName = "photo_templates")
data class PhotoTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val captureCount: Int,
    val countdownSeconds: Int,
    val layoutJson: String,
    val frameOverlayJson: String?,
    val backgroundUri: String?,
    val canvasWidth: Int,
    val canvasHeight: Int,
    val frameOnTop: Int = 1,
)

@Entity(tableName = "booth_sessions")
data class BoothSessionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val clientName: String = "",
    val templateId: String? = null,
    val enableCollage: Int = 1,
    val enableGif: Int = 0,
    val enableBoomerang: Int = 0,
    val enableSinglePhoto: Int = 0,
    // Snapshot layout dari template
    val captureCount: Int,
    val countdownSeconds: Int,
    val layoutJson: String,
    val frameOverlayJson: String?,
    val backgroundUri: String?,
    val canvasWidth: Int,
    val canvasHeight: Int,
    val frameOnTop: Int = 1,
)
