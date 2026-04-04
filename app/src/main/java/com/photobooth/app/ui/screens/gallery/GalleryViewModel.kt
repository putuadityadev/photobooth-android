package com.photobooth.app.ui.screens.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photobooth.app.data.model.MediaItem
import com.photobooth.app.data.repository.MediaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

// Satu group = 1 hasil collage + N foto asli
data class MediaGroup(
    val groupId: String,
    val result: MediaItem,          // foto hasil dengan frame
    val rawPhotos: List<MediaItem>, // foto asli tanpa frame
    val createdAt: Long,
)

@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val mediaRepository: MediaRepository
) : ViewModel() {

    // Hanya tampilkan hasil (bukan raw) sebagai representasi group
    val mediaGroups: StateFlow<List<MediaGroup>> = mediaRepository.getAllMedia()
        .map { allItems ->
            // Kelompokkan berdasarkan groupId
            val grouped = allItems.groupBy { it.groupId }
            grouped.entries
                .mapNotNull { (groupId, items) ->
                    val result = items.firstOrNull { !it.isRawCapture } ?: return@mapNotNull null
                    val raws = items.filter { it.isRawCapture }
                    MediaGroup(groupId = groupId, result = result, rawPhotos = raws, createdAt = result.createdAt)
                }
                .sortedByDescending { it.createdAt }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Untuk item lama tanpa groupId — tampilkan langsung
    val ungroupedItems: StateFlow<List<MediaItem>> = mediaRepository.getAllMedia()
        .map { items -> items.filter { it.groupId.isBlank() && !it.isRawCapture } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun deleteGroup(groupId: String) {
        viewModelScope.launch {
            val items = mediaRepository.getByGroupId(groupId)
            items.forEach { mediaRepository.deleteMedia(it.id) }
        }
    }

    fun deleteItem(id: String) {
        viewModelScope.launch { mediaRepository.deleteMedia(id) }
    }

    fun saveToGallery(filePath: String): Boolean = mediaRepository.saveToGallery(filePath)
}
