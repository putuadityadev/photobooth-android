package com.photobooth.app.ui.screens.frontpage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photobooth.app.data.model.BoothSession
import com.photobooth.app.data.model.SessionFeature
import com.photobooth.app.data.model.activeFeatures
import com.photobooth.app.data.repository.AppSettingsRepository
import com.photobooth.app.data.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FrontpageViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val appSettingsRepository: AppSettingsRepository
) : ViewModel() {

    val sessions: StateFlow<List<BoothSession>> = sessionRepository.getAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appSettings: StateFlow<com.photobooth.app.ui.screens.settings.AppSettings?> = appSettingsRepository.getSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Session yang sedang dipilih (null = belum pilih session)
    private val _selectedSession = MutableStateFlow<BoothSession?>(null)
    val selectedSession: StateFlow<BoothSession?> = _selectedSession.asStateFlow()

    fun selectSession(session: BoothSession) {
        _selectedSession.update { session }
    }

    fun clearSelectedSession() {
        _selectedSession.update { null }
    }

    fun getActiveFeatures(session: BoothSession): List<SessionFeature> = session.activeFeatures()

    /**
     * Update camera source dari camera selection dialog.
     * @param source "front", "back", atau "uvc"
     * @param externalCameraId ID kamera eksternal (e.g. "usb_3003"), null jika bukan UVC
     */
    fun updateCameraSource(source: String, externalCameraId: String?) {
        viewModelScope.launch {
            val current = appSettingsRepository.getSettings().first()
            appSettingsRepository.updateSettings(
                current.copy(
                    cameraSource = source,
                    externalCameraId = externalCameraId ?: current.externalCameraId
                )
            )
        }
    }
}
