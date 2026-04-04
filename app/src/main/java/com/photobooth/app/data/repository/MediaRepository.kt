package com.photobooth.app.data.repository

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.photobooth.app.data.db.MediaItemDao
import com.photobooth.app.data.db.MediaItemEntity
import com.photobooth.app.data.model.CaptureMode
import com.photobooth.app.data.model.MediaItem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.io.FileInputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: MediaItemDao
) {
    fun getAllMedia(): Flow<List<MediaItem>> = dao.getAllItems().map { list ->
        list.map { it.toModel() }
    }

    suspend fun saveMedia(filePath: String, captureMode: CaptureMode, groupId: String = "", isRawCapture: Boolean = false): String {
        val id = UUID.randomUUID().toString()
        dao.insert(MediaItemEntity(
            id = id,
            filePath = filePath,
            thumbnailPath = null,
            captureMode = captureMode.name,
            createdAt = System.currentTimeMillis(),
            groupId = groupId,
            isRawCapture = if (isRawCapture) 1 else 0
        ))
        return id
    }

    suspend fun getById(id: String): MediaItem? = dao.getById(id)?.toModel()

    suspend fun getByGroupId(groupId: String): List<MediaItem> =
        dao.getByGroupId(groupId).map { it.toModel() }

    fun getResultItems(): Flow<List<MediaItem>> =
        dao.getResultItems().map { list -> list.map { it.toModel() } }

    suspend fun deleteMedia(id: String) = dao.delete(id)

    /**
     * Simpan file ke gallery HP via MediaStore.
     * Return true jika berhasil.
     */
    fun saveToGallery(filePath: String): Boolean {
        return try {
            val file = File(filePath)
            val mimeType = if (filePath.endsWith(".gif")) "image/gif" else "image/jpeg"
            val displayName = "Photobooth_${System.currentTimeMillis()}.${if (filePath.endsWith(".gif")) "gif" else "jpg"}"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.DATE_ADDED, System.currentTimeMillis() / 1000)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Photobooth")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false

            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(file).use { it.copyTo(out) }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun MediaItemEntity.toModel() = MediaItem(
        id = id,
        filePath = filePath,
        thumbnailPath = thumbnailPath,
        captureMode = CaptureMode.valueOf(captureMode),
        createdAt = createdAt,
        groupId = groupId,
        isRawCapture = isRawCapture == 1
    )
}
