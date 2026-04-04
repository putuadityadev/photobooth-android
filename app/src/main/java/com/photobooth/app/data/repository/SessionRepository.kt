package com.photobooth.app.data.repository

import com.photobooth.app.data.db.BoothSessionDao
import com.photobooth.app.data.db.BoothSessionEntity
import com.photobooth.app.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepository @Inject constructor(
    private val dao: BoothSessionDao
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun getAllSessions(): Flow<List<BoothSession>> = dao.getAllSessions().map { list ->
        list.map { it.toModel() }
    }

    suspend fun getSessionById(id: String): BoothSession? = dao.getById(id)?.toModel()

    suspend fun createSession(session: BoothSession) = dao.insert(session.toEntity())

    suspend fun deleteSession(id: String) = dao.delete(id)

    suspend fun updateSession(session: BoothSession) = dao.insert(session.toEntity())

    suspend fun updateLayout(sessionId: String, slots: List<PhotoSlot>, captureCount: Int) {
        val existing = dao.getById(sessionId) ?: return
        dao.insert(existing.copy(layoutJson = json.encodeToString(slots), captureCount = captureCount))
    }

    suspend fun updateFrameOverlay(sessionId: String, frameOverlay: FrameOverlay?) {
        val existing = dao.getById(sessionId) ?: return
        dao.insert(existing.copy(frameOverlayJson = frameOverlay?.let { json.encodeToString(it) }))
    }

    suspend fun updateCanvasSize(sessionId: String, width: Int, height: Int) {
        val existing = dao.getById(sessionId) ?: return
        dao.insert(existing.copy(canvasWidth = width, canvasHeight = height))
    }

    suspend fun updateFrameOnTop(sessionId: String, frameOnTop: Boolean) {
        val existing = dao.getById(sessionId) ?: return
        dao.insert(existing.copy(frameOnTop = if (frameOnTop) 1 else 0))
    }

    private fun BoothSessionEntity.toModel(): BoothSession {
        val slots = try { json.decodeFromString<List<PhotoSlot>>(layoutJson) } catch (e: Exception) { defaultFourSlots() }
        val frame = try { frameOverlayJson?.let { json.decodeFromString<FrameOverlay>(it) } } catch (e: Exception) { null }
        return BoothSession(
            id = id, name = name, clientName = clientName, templateId = templateId,
            enableCollage = enableCollage == 1, enableGif = enableGif == 1,
            enableBoomerang = enableBoomerang == 1, enableSinglePhoto = enableSinglePhoto == 1,
            captureCount = captureCount, countdownSeconds = countdownSeconds,
            layout = CollageLayout(slots), frameOverlay = frame, backgroundUri = backgroundUri,
            canvasWidth = canvasWidth, canvasHeight = canvasHeight, frameOnTop = frameOnTop == 1,
        )
    }

    private fun BoothSession.toEntity() = BoothSessionEntity(
        id = id, name = name, clientName = clientName, templateId = templateId,
        enableCollage = if (enableCollage) 1 else 0, enableGif = if (enableGif) 1 else 0,
        enableBoomerang = if (enableBoomerang) 1 else 0, enableSinglePhoto = if (enableSinglePhoto) 1 else 0,
        captureCount = captureCount, countdownSeconds = countdownSeconds,
        layoutJson = json.encodeToString(layout.slots), frameOverlayJson = frameOverlay?.let { json.encodeToString(it) },
        backgroundUri = backgroundUri, canvasWidth = canvasWidth, canvasHeight = canvasHeight,
        frameOnTop = if (frameOnTop) 1 else 0,
    )
}
