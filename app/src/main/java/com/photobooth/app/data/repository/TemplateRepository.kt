package com.photobooth.app.data.repository

import com.photobooth.app.data.db.PhotoTemplateDao
import com.photobooth.app.data.db.PhotoTemplateEntity
import com.photobooth.app.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TemplateRepository @Inject constructor(
    private val dao: PhotoTemplateDao
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun getAllTemplates(): Flow<List<PhotoTemplate>> = dao.getAllTemplates().map { list ->
        list.map { it.toModel() }
    }

    suspend fun getById(id: String): PhotoTemplate? = dao.getById(id)?.toModel()

    suspend fun save(template: PhotoTemplate) = dao.insert(template.toEntity())

    suspend fun delete(id: String) = dao.delete(id)

    suspend fun updateLayout(id: String, slots: List<PhotoSlot>, captureCount: Int) {
        val existing = dao.getById(id) ?: return
        dao.insert(existing.copy(layoutJson = json.encodeToString(slots), captureCount = captureCount))
    }

    suspend fun updateFrameOverlay(id: String, frameOverlay: FrameOverlay?) {
        val existing = dao.getById(id) ?: return
        dao.insert(existing.copy(frameOverlayJson = frameOverlay?.let { json.encodeToString(it) }))
    }

    suspend fun updateCanvasSize(id: String, width: Int, height: Int) {
        val existing = dao.getById(id) ?: return
        dao.insert(existing.copy(canvasWidth = width, canvasHeight = height))
    }

    suspend fun updateFrameOnTop(id: String, frameOnTop: Boolean) {
        val existing = dao.getById(id) ?: return
        dao.insert(existing.copy(frameOnTop = if (frameOnTop) 1 else 0))
    }

    private fun PhotoTemplateEntity.toModel(): PhotoTemplate {
        val slots = try { json.decodeFromString<List<PhotoSlot>>(layoutJson) } catch (e: Exception) { defaultFourSlots() }
        val frame = try { frameOverlayJson?.let { json.decodeFromString<FrameOverlay>(it) } } catch (e: Exception) { null }
        return PhotoTemplate(id = id, name = name, captureCount = captureCount, countdownSeconds = countdownSeconds,
            layout = CollageLayout(slots), frameOverlay = frame, backgroundUri = backgroundUri,
            canvasWidth = canvasWidth, canvasHeight = canvasHeight, frameOnTop = frameOnTop == 1)
    }

    private fun PhotoTemplate.toEntity() = PhotoTemplateEntity(
        id = id, name = name, captureCount = captureCount, countdownSeconds = countdownSeconds,
        layoutJson = json.encodeToString(layout.slots), frameOverlayJson = frameOverlay?.let { json.encodeToString(it) },
        backgroundUri = backgroundUri, canvasWidth = canvasWidth, canvasHeight = canvasHeight,
        frameOnTop = if (frameOnTop) 1 else 0
    )
}
