package com.photobooth.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photobooth.app.data.model.BoothSession
import com.photobooth.app.data.model.PhotoTemplate
import com.photobooth.app.data.repository.AppSettingsRepository
import com.photobooth.app.data.repository.SessionRepository
import com.photobooth.app.data.repository.TemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val templateRepository: TemplateRepository,
    private val appSettingsRepository: AppSettingsRepository,
) : ViewModel() {

    val sessions: StateFlow<List<BoothSession>> = sessionRepository.getAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val templates: StateFlow<List<PhotoTemplate>> = templateRepository.getAllTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appSettings: StateFlow<AppSettings> = appSettingsRepository.getSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    // ── Template ─────────────────────────────────────────────────────────────
    fun createNewTemplate() {
        viewModelScope.launch {
            templateRepository.save(PhotoTemplate(name = "Template Baru"))
        }
    }

    fun deleteTemplate(id: String) {
        viewModelScope.launch { templateRepository.delete(id) }
    }

    // ── Session ──────────────────────────────────────────────────────────────
    fun createNewSession() {
        viewModelScope.launch {
            sessionRepository.createSession(BoothSession(name = "Sesi Baru", enableCollage = true))
        }
    }

    fun deleteSession(id: String) {
        viewModelScope.launch { sessionRepository.deleteSession(id) }
    }

    fun updateSessionName(id: String, name: String) {
        viewModelScope.launch {
            val session = sessionRepository.getSessionById(id) ?: return@launch
            sessionRepository.updateSession(session.copy(name = name))
        }
    }

    fun updateClientName(id: String, clientName: String) {
        viewModelScope.launch {
            val session = sessionRepository.getSessionById(id) ?: return@launch
            sessionRepository.updateSession(session.copy(clientName = clientName))
        }
    }

    fun updateSessionTemplate(sessionId: String, templateId: String?) {
        viewModelScope.launch {
            val session = sessionRepository.getSessionById(sessionId) ?: return@launch
            if (templateId != null) {
                val template = templateRepository.getById(templateId)
                if (template != null) {
                    // Snapshot layout dari template ke session
                    sessionRepository.updateSession(session.copy(
                        templateId = templateId,
                        captureCount = template.captureCount,
                        countdownSeconds = template.countdownSeconds,
                        layout = template.layout,
                        frameOverlay = template.frameOverlay,
                        backgroundUri = template.backgroundUri,
                        canvasWidth = template.canvasWidth,
                        canvasHeight = template.canvasHeight,
                        frameOnTop = template.frameOnTop,
                    ))
                    return@launch
                }
            }
            sessionRepository.updateSession(session.copy(templateId = templateId))
        }
    }

    fun toggleFeature(sessionId: String, feature: String, enabled: Boolean) {
        viewModelScope.launch {
            val session = sessionRepository.getSessionById(sessionId) ?: return@launch
            val updated = when (feature) {
                "collage" -> session.copy(enableCollage = enabled)
                "gif" -> session.copy(enableGif = enabled)
                "boomerang" -> session.copy(enableBoomerang = enabled)
                "photo" -> session.copy(enableSinglePhoto = enabled)
                else -> session
            }
            sessionRepository.updateSession(updated)
        }
    }

    // ── App Settings ─────────────────────────────────────────────────────────
    fun setMirrorPreview(value: Boolean) {
        viewModelScope.launch { appSettingsRepository.setMirrorPreview(value) }
    }

    fun setShowGallery(value: Boolean) {
        viewModelScope.launch { appSettingsRepository.setShowGallery(value) }
    }

    fun setCameraSource(source: String) {
        viewModelScope.launch { appSettingsRepository.setCameraSource(source) }
    }

    fun setExternalCameraId(id: String) {
        viewModelScope.launch { appSettingsRepository.setExternalCameraId(id) }
    }
}

data class AppSettings(
    val mirrorPreview: Boolean = true,
    val showGalleryOnFrontpage: Boolean = true,
    val cameraSource: String = "back",      // "back", "front", "external"
    val externalCameraId: String = "",      // camera ID untuk kamera eksternal
)
