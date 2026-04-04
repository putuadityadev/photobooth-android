package com.photobooth.app.ui.screens.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photobooth.app.data.repository.MediaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ResultUiState(
    val filePath: String? = null,
    val isLoading: Boolean = true,
    val savedToGallery: Boolean = false,
)

@HiltViewModel
class ResultViewModel @Inject constructor(
    private val mediaRepository: MediaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ResultUiState())
    val uiState: StateFlow<ResultUiState> = _uiState.asStateFlow()

    fun loadMedia(mediaId: String) {
        viewModelScope.launch {
            val media = mediaRepository.getById(mediaId)
            _uiState.update { ResultUiState(filePath = media?.filePath, isLoading = false) }
        }
    }

    fun saveToGallery() {
        val path = _uiState.value.filePath ?: return
        viewModelScope.launch {
            val success = mediaRepository.saveToGallery(path)
            _uiState.update { it.copy(savedToGallery = success) }
        }
    }
}
