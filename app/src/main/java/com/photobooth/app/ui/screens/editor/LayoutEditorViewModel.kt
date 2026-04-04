package com.photobooth.app.ui.screens.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photobooth.app.data.model.*
import com.photobooth.app.data.repository.TemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditorUiState(
    val sessionId: String = "",
    val templateName: String = "Template Baru",
    val slots: List<PhotoSlot> = defaultFourSlots(),
    val selectedSlotId: Int? = null,
    val captureCount: Int = 4,
    val canvasRatio: String = "4:3",
    val canvasWidthPx: Int = 1200,
    val canvasHeightPx: Int = 1800,
    val frameOverlay: FrameOverlay? = null,
    val frameOnTop: Boolean = true,
    val selectionMode: String = "slot",
)

@HiltViewModel
class LayoutEditorViewModel @Inject constructor(
    private val templateRepository: TemplateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    fun loadSession(templateId: String) {
        viewModelScope.launch {
            var template = templateRepository.getById(templateId)
            if (template == null) {
                val newTemplate = PhotoTemplate(id = templateId, name = "Template Baru", captureCount = 4)
                templateRepository.save(newTemplate)
                template = newTemplate
            }
            _uiState.update {
                it.copy(
                    sessionId = templateId,
                    templateName = template.name,
                    slots = template.layout.slots,
                    captureCount = template.captureCount,
                    frameOverlay = template.frameOverlay,
                    frameOnTop = template.frameOnTop,
                    canvasWidthPx = template.canvasWidth,
                    canvasHeightPx = template.canvasHeight,
                    canvasRatio = ratioFromSize(template.canvasWidth, template.canvasHeight),
                )
            }
        }
    }

    fun updateTemplateName(name: String) {
        _uiState.update { it.copy(templateName = name) }
        viewModelScope.launch {
            val existing = templateRepository.getById(_uiState.value.sessionId) ?: return@launch
            templateRepository.save(existing.copy(name = name))
        }
    }

    fun setCanvasRatio(ratio: String) {
        val pair = sizeFromRatio(ratio, _uiState.value.canvasWidthPx)
        _uiState.update { it.copy(canvasRatio = ratio, canvasWidthPx = pair.first, canvasHeightPx = pair.second) }
    }

    fun setCanvasSizePx(width: Int, height: Int) {
        _uiState.update { it.copy(canvasWidthPx = width, canvasHeightPx = height, canvasRatio = "custom") }
    }

    fun selectSlot(id: Int) = _uiState.update { it.copy(selectedSlotId = id, selectionMode = "slot") }
    fun deselectAll() = _uiState.update { it.copy(selectedSlotId = null, selectionMode = "none") }

    fun setCaptureCount(count: Int) {
        _uiState.update { it.copy(captureCount = count) }
        autoLayout()
    }

    fun updateSlotPosition(id: Int, x: Float, y: Float) {
        _uiState.update { state ->
            state.copy(slots = state.slots.map { slot ->
                if (slot.id == id) slot.copy(x = x, y = y) else slot
            })
        }
    }

    fun updateSlotSize(id: Int, w: Float, h: Float) {
        _uiState.update { state ->
            state.copy(slots = state.slots.map { slot ->
                if (slot.id == id) slot.copy(width = w, height = h) else slot
            })
        }
    }

    fun updateSlotRotation(id: Int, r: Float) {
        _uiState.update { state ->
            state.copy(slots = state.slots.map { slot ->
                if (slot.id == id) slot.copy(rotation = r) else slot
            })
        }
    }

    fun updateSlotKeepAspectRatio(id: Int, keep: Boolean) {
        _uiState.update { state ->
            state.copy(slots = state.slots.map { slot ->
                if (slot.id == id) slot.copy(keepAspectRatio = keep) else slot
            })
        }
    }

    fun toggleSlotLock(id: Int) {
        _uiState.update { state ->
            state.copy(slots = state.slots.map { slot ->
                if (slot.id == id) slot.copy(isLocked = !slot.isLocked) else slot
            })
        }
    }

    fun moveSlotUp(id: Int) {
        val slots = _uiState.value.slots.toMutableList()
        val idx = slots.indexOfFirst { it.id == id }
        if (idx > 0) {
            val tmp = slots[idx]; slots[idx] = slots[idx - 1]; slots[idx - 1] = tmp
            _uiState.update { it.copy(slots = slots) }
        }
    }

    fun moveSlotDown(id: Int) {
        val slots = _uiState.value.slots.toMutableList()
        val idx = slots.indexOfFirst { it.id == id }
        if (idx < slots.size - 1) {
            val tmp = slots[idx]; slots[idx] = slots[idx + 1]; slots[idx + 1] = tmp
            _uiState.update { it.copy(slots = slots) }
        }
    }

    fun duplicateSlot(id: Int) {
        val source = _uiState.value.slots.find { it.id == id } ?: return
        val newId = (_uiState.value.slots.maxOfOrNull { slot -> slot.id } ?: -1) + 1
        val duplicate = source.copy(id = newId, x = (source.x + 0.03f).coerceAtMost(0.9f), y = (source.y + 0.03f).coerceAtMost(0.9f))
        _uiState.update { state ->
            state.copy(slots = state.slots + duplicate, selectedSlotId = newId, selectionMode = "slot")
        }
    }

    fun updateSlotCaptureIndex(id: Int, captureIndex: Int) {
        _uiState.update { state ->
            state.copy(slots = state.slots.map { slot ->
                if (slot.id == id) slot.copy(captureIndex = captureIndex) else slot
            })
        }
    }

    fun alignSlot(id: Int, alignment: String) {
        val slot = _uiState.value.slots.find { it.id == id } ?: return
        val newX = when (alignment) {
            "left" -> 0f; "center_h" -> (1f - slot.width) / 2f; "right" -> 1f - slot.width; else -> slot.x
        }
        val newY = when (alignment) {
            "top" -> 0f; "center_v" -> (1f - slot.height) / 2f; "bottom" -> 1f - slot.height; else -> slot.y
        }
        updateSlotPosition(id, newX, newY)
    }

    fun deleteSlot(id: Int) {
        _uiState.update { state ->
            state.copy(slots = state.slots.filter { slot -> slot.id != id }, selectedSlotId = null)
        }
    }

    fun addSlot() {
        val newId = (_uiState.value.slots.maxOfOrNull { slot -> slot.id } ?: -1) + 1
        val defaultW = 0.3f
        val defaultH = defaultW * 4f / 3f
        val newSlot = PhotoSlot(newId, 0.1f, 0.1f, defaultW, defaultH)
        _uiState.update { state ->
            state.copy(slots = state.slots + newSlot, selectedSlotId = newId, selectionMode = "slot")
        }
    }

    fun autoLayout() {
        _uiState.update { state -> state.copy(slots = buildAutoLayout(state.captureCount)) }
    }

    fun applyTemplate(template: String) {
        val p = 0.02f
        val slots = when (template) {
            "strip_2x1" -> listOf(PhotoSlot(0, p, p, 1f - p * 2, 0.48f - p), PhotoSlot(1, p, 0.52f, 1f - p * 2, 0.48f - p))
            "strip_4x1" -> listOf(PhotoSlot(0, p, p, 1f - p * 2, 0.22f - p), PhotoSlot(1, p, 0.26f, 1f - p * 2, 0.22f - p), PhotoSlot(2, p, 0.51f, 1f - p * 2, 0.22f - p), PhotoSlot(3, p, 0.76f, 1f - p * 2, 0.22f - p))
            "grid_2x2" -> defaultFourSlots()
            "grid_2x3" -> listOf(PhotoSlot(0, p, p, 0.48f - p, 0.31f - p), PhotoSlot(1, 0.52f, p, 0.48f - p, 0.31f - p), PhotoSlot(2, p, 0.35f, 0.48f - p, 0.31f - p), PhotoSlot(3, 0.52f, 0.35f, 0.48f - p, 0.31f - p), PhotoSlot(4, p, 0.68f, 0.48f - p, 0.31f - p), PhotoSlot(5, 0.52f, 0.68f, 0.48f - p, 0.31f - p))
            "big_plus_2" -> listOf(PhotoSlot(0, p, p, 0.58f - p, 1f - p * 2), PhotoSlot(1, 0.62f, p, 0.36f - p, 0.48f - p), PhotoSlot(2, 0.62f, 0.52f, 0.36f - p, 0.48f - p))
            else -> defaultFourSlots()
        }
        _uiState.update { state -> state.copy(slots = slots, captureCount = slots.size) }
    }

    fun selectFrameMode() = _uiState.update { it.copy(selectionMode = "frame", selectedSlotId = null) }

    fun setFrameOverlay(uri: String) {
        _uiState.update { it.copy(frameOverlay = FrameOverlay(uri = uri), selectionMode = "frame", selectedSlotId = null) }
    }

    fun removeFrameOverlay() = _uiState.update { it.copy(frameOverlay = null, selectionMode = "slot") }

    fun updateFramePosition(x: Float, y: Float) {
        _uiState.update { s -> s.copy(frameOverlay = s.frameOverlay?.copy(x = x, y = y)) }
    }

    fun updateFrameSize(width: Float, height: Float) {
        _uiState.update { s -> s.copy(frameOverlay = s.frameOverlay?.copy(width = width, height = height)) }
    }

    fun updateFrameOpacity(opacity: Float) {
        _uiState.update { s -> s.copy(frameOverlay = s.frameOverlay?.copy(opacity = opacity)) }
    }

    fun resetFrameToFullCanvas() {
        _uiState.update { s -> s.copy(frameOverlay = s.frameOverlay?.copy(x = 0f, y = 0f, width = 1f, height = 1f)) }
    }

    fun toggleFrameLock() {
        val current = _uiState.value.frameOverlay ?: return
        _uiState.update { it.copy(frameOverlay = current.copy(isLocked = !current.isLocked)) }
    }

    fun setFrameOnTop(onTop: Boolean) = _uiState.update { it.copy(frameOnTop = onTop) }

    fun saveLayout() {
        viewModelScope.launch {
            val s = _uiState.value
            templateRepository.updateLayout(s.sessionId, s.slots, s.captureCount)
            templateRepository.updateFrameOverlay(s.sessionId, s.frameOverlay)
            templateRepository.updateCanvasSize(s.sessionId, s.canvasWidthPx, s.canvasHeightPx)
            templateRepository.updateFrameOnTop(s.sessionId, s.frameOnTop)
        }
    }

    private fun buildAutoLayout(count: Int): List<PhotoSlot> {
        val p = 0.02f
        return when (count) {
            1 -> listOf(PhotoSlot(0, p, p, 1f - p * 2, (1f - p * 2) * 4f / 3f))
            2 -> listOf(PhotoSlot(0, p, p, 0.48f - p, (0.48f - p) * 4f / 3f), PhotoSlot(1, 0.52f, p, 0.48f - p, (0.48f - p) * 4f / 3f))
            3 -> listOf(PhotoSlot(0, p, p, 0.31f - p, (0.31f - p) * 4f / 3f), PhotoSlot(1, 0.34f, p, 0.31f - p, (0.31f - p) * 4f / 3f), PhotoSlot(2, 0.67f, p, 0.31f - p, (0.31f - p) * 4f / 3f))
            4 -> { val w = 0.46f; val h = w * 4f / 3f; listOf(PhotoSlot(0, 0.02f, 0.02f, w, h), PhotoSlot(1, 0.52f, 0.02f, w, h), PhotoSlot(2, 0.02f, 0.02f + h + 0.03f, w, h), PhotoSlot(3, 0.52f, 0.02f + h + 0.03f, w, h)) }
            6 -> { val w = 0.31f - p; val h = w * 4f / 3f; listOf(PhotoSlot(0, p, p, w, h), PhotoSlot(1, 0.34f, p, w, h), PhotoSlot(2, 0.67f, p, w, h), PhotoSlot(3, p, p + h + 0.03f, w, h), PhotoSlot(4, 0.34f, p + h + 0.03f, w, h), PhotoSlot(5, 0.67f, p + h + 0.03f, w, h)) }
            else -> defaultFourSlots()
        }
    }

    private fun ratioFromSize(w: Int, h: Int): String {
        val r = w.toFloat() / h.toFloat()
        return when {
            r in 1.32f..1.34f -> "4:3"; r in 1.49f..1.51f -> "3:2"; r in 0.99f..1.01f -> "1:1"
            r in 1.77f..1.78f -> "16:9"; r in 0.74f..0.76f -> "3:4"; else -> "custom"
        }
    }

    private fun sizeFromRatio(ratio: String, baseWidth: Int): Pair<Int, Int> = when (ratio) {
        "4:3" -> Pair(baseWidth, baseWidth * 3 / 4); "3:2" -> Pair(baseWidth, baseWidth * 2 / 3)
        "1:1" -> Pair(baseWidth, baseWidth); "16:9" -> Pair(baseWidth, baseWidth * 9 / 16)
        "3:4" -> Pair(baseWidth, baseWidth * 4 / 3); else -> Pair(baseWidth, baseWidth * 3 / 4)
    }
}