package com.photobooth.app.ui.screens.editor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.photobooth.app.data.model.FrameOverlay
import com.photobooth.app.data.model.PhotoSlot
import com.photobooth.app.ui.theme.PrimaryBlue
import com.photobooth.app.ui.theme.SecondaryBlue
import com.photobooth.app.ui.theme.SurfaceDark

@Composable
fun LayoutEditorScreen(
    sessionId: String,
    onBack: () -> Unit,
    viewModel: LayoutEditorViewModel = hiltViewModel<LayoutEditorViewModel>()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val framePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            context.contentResolver.takePersistableUriPermission(it, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            viewModel.setFrameOverlay(it.toString())
        }
    }

    LaunchedEffect(sessionId) { viewModel.loadSession(sessionId) }

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF0D0D0D))) {
        LeftPanel(uiState = uiState, viewModel = viewModel, framePicker = { framePicker.launch(arrayOf("image/png", "image/*")) }, onBack = onBack)
        Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(24.dp), contentAlignment = Alignment.Center) {
            CanvasEditor(
                slots = uiState.slots,
                selectedSlotId = uiState.selectedSlotId,
                frameOverlay = uiState.frameOverlay,
                isFrameSelected = uiState.selectionMode == "frame",
                frameOnTop = uiState.frameOnTop,
                canvasRatioW = uiState.canvasWidthPx.toFloat(),
                canvasRatioH = uiState.canvasHeightPx.toFloat(),
                onSlotSelected = { viewModel.selectSlot(it) },
                onSlotMoved = { id, x, y -> viewModel.updateSlotPosition(id, x, y) },
                onToggleSlotLock = { viewModel.toggleSlotLock(it) },
                onFrameSelected = { viewModel.selectFrameMode() },
                onFrameMoved = { x, y -> viewModel.updateFramePosition(x, y) },
                onToggleFrameLock = { viewModel.toggleFrameLock() },
            )
        }
    }
}
@Composable
private fun LeftPanel(uiState: EditorUiState, viewModel: LayoutEditorViewModel, framePicker: () -> Unit, onBack: () -> Unit) {
    var widthText by remember { mutableStateOf<String>(uiState.canvasWidthPx.toString()) }
    var heightText by remember { mutableStateOf<String>(uiState.canvasHeightPx.toString()) }
    LaunchedEffect(uiState.canvasWidthPx, uiState.canvasHeightPx) {
        widthText = uiState.canvasWidthPx.toString()
        heightText = uiState.canvasHeightPx.toString()
    }
    Column(
        modifier = Modifier.width(270.dp).fillMaxHeight().background(SurfaceDark)
            .verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White) }
            Text("Layout Editor", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        // Nama template
        var nameText by remember { mutableStateOf<String>(uiState.templateName) }
        LaunchedEffect(uiState.templateName) { nameText = uiState.templateName }
        OutlinedTextField(
            value = nameText,
            onValueChange = { nameText = it },
            label = { Text("Nama Template", fontSize = 10.sp) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            trailingIcon = {
                IconButton(onClick = { viewModel.updateTemplateName(nameText) }) {
                    Icon(Icons.Default.Check, contentDescription = "Save", tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                focusedBorderColor = PrimaryBlue, unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                focusedLabelColor = Color.White.copy(alpha = 0.7f), unfocusedLabelColor = Color.White.copy(alpha = 0.4f)
            )
        )
        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
        SectionLabel("Jumlah Foto")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(1, 2, 3, 4, 6).forEach { count ->
                FilterChip(selected = uiState.captureCount == count, onClick = { viewModel.setCaptureCount(count) },
                    label = { Text("$count", fontSize = 12.sp) }, modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlue, selectedLabelColor = Color.White))
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
        SectionLabel("Ukuran Canvas")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            PixelInput("W", widthText, { widthText = it }, Modifier.weight(1f))
            Text("x", color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
            PixelInput("H", heightText, { heightText = it }, Modifier.weight(1f))
            IconButton(
                onClick = {
                    val w = widthText.toIntOrNull()?.coerceIn(400, 6000) ?: uiState.canvasWidthPx
                    val h = heightText.toIntOrNull()?.coerceIn(400, 6000) ?: uiState.canvasHeightPx
                    viewModel.setCanvasSizePx(w, h)
                },
                modifier = Modifier.size(36.dp).background(PrimaryBlue, RoundedCornerShape(8.dp))
            ) { Icon(Icons.Default.Check, contentDescription = "Apply", tint = Color.White, modifier = Modifier.size(18.dp)) }
        }
        Text("${uiState.canvasWidthPx} x ${uiState.canvasHeightPx} px", color = Color.White.copy(alpha = 0.4f), fontSize = 10.sp)
        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
        SectionLabel("Template")
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Strip 2x1" to "strip_2x1", "Strip 4x1" to "strip_4x1", "Grid 2x2" to "grid_2x2", "Grid 2x3" to "grid_2x3", "Besar + 2 Kecil" to "big_plus_2").forEach { (label, key) ->
                OutlinedButton(onClick = { viewModel.applyTemplate(key) }, modifier = Modifier.fillMaxWidth().height(36.dp),
                    shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 8.dp)) { Text(label, fontSize = 12.sp) }
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
        SectionLabel("Urutan Layer")
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF2A2A2A))) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Atas", color = Color.White.copy(alpha = 0.4f), fontSize = 9.sp)

                // Urutan render: index 0 = paling bawah, index terakhir = paling atas
                // Tampilkan dari atas ke bawah (reverse)
                val orderedSlots = uiState.slots.reversed()

                if (uiState.frameOnTop) {
                    // Frame paling atas — bisa diturunkan
                    FrameLayerItem(
                        isLocked = uiState.frameOverlay?.isLocked ?: false,
                        onToggleLock = { viewModel.toggleFrameLock() },
                        onMoveUp = null,
                        onMoveDown = { viewModel.setFrameOnTop(false) }
                    )
                }

                orderedSlots.forEach { slot ->
                    SlotLayerItem(
                        slot = slot,
                        isSelected = uiState.selectedSlotId == slot.id,
                        onSelect = { viewModel.selectSlot(slot.id) },
                        onMoveUp = { viewModel.moveSlotUp(slot.id) },
                        onMoveDown = { viewModel.moveSlotDown(slot.id) },
                        onToggleLock = { viewModel.toggleSlotLock(slot.id) }
                    )
                }

                if (!uiState.frameOnTop) {
                    // Frame paling bawah — bisa dinaikkan
                    FrameLayerItem(
                        isLocked = uiState.frameOverlay?.isLocked ?: false,
                        onToggleLock = { viewModel.toggleFrameLock() },
                        onMoveUp = { viewModel.setFrameOnTop(true) },
                        onMoveDown = null
                    )
                }

                Text("Bawah", color = Color.White.copy(alpha = 0.4f), fontSize = 9.sp)
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
        FrameSection(uiState, viewModel, framePicker)
        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
        SlotSection(uiState, viewModel, uiState.canvasWidthPx, uiState.canvasHeightPx)
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(onClick = { viewModel.addSlot() }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Tambah Slot")
        }
        Button(onClick = { viewModel.autoLayout() }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = SecondaryBlue)) {
            Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Auto Layout")
        }
        Button(onClick = { viewModel.saveLayout(); onBack() }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Simpan Layout")
        }
    }
}

@Composable
private fun FrameSection(uiState: EditorUiState, viewModel: LayoutEditorViewModel, framePicker: () -> Unit) {
    SectionLabel("Frame Overlay (PNG)")
    if (uiState.frameOverlay == null) {
        Button(onClick = framePicker, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = SecondaryBlue)) {
            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp)); Text("Import PNG Frame")
        }
        return
    }
    val frame = uiState.frameOverlay
    Box(modifier = Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2A2A2A))
        .border(if (uiState.selectionMode == "frame") 2.dp else 1.dp,
            if (uiState.selectionMode == "frame") PrimaryBlue else Color.White.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
        .clickable { viewModel.selectFrameMode() }
    ) {
        AsyncImage(model = Uri.parse(frame.uri), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(4.dp))
        if (uiState.selectionMode == "frame") {
            Box(modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).background(PrimaryBlue, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                Text("Dipilih", color = Color.White, fontSize = 10.sp)
            }
        }
    }
    if (uiState.selectionMode == "frame") {
        Spacer(Modifier.height(4.dp))
        SliderControl("Posisi X: ${(frame.x * 100).toInt()}%", frame.x, -0.5f..1f) { viewModel.updateFramePosition(it, frame.y) }
        SliderControl("Posisi Y: ${(frame.y * 100).toInt()}%", frame.y, -0.5f..1f) { viewModel.updateFramePosition(frame.x, it) }
        SliderControl("Skala Lebar: ${(frame.width * 100).toInt()}%", frame.width, 0.1f..2f) { viewModel.updateFrameSize(it, frame.height) }
        SliderControl("Skala Tinggi: ${(frame.height * 100).toInt()}%", frame.height, 0.1f..2f) { viewModel.updateFrameSize(frame.width, it) }
        SliderControl("Opacity: ${(frame.opacity * 100).toInt()}%", frame.opacity, 0.1f..1f) { viewModel.updateFrameOpacity(it) }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { viewModel.resetFrameToFullCanvas() }, modifier = Modifier.weight(1f).height(36.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White), contentPadding = PaddingValues(horizontal = 4.dp)) { Text("Reset", fontSize = 11.sp) }
            OutlinedButton(onClick = framePicker, modifier = Modifier.weight(1f).height(36.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SecondaryBlue), contentPadding = PaddingValues(horizontal = 4.dp)) { Text("Ganti", fontSize = 11.sp) }
        }
        Button(onClick = { viewModel.removeFrameOverlay() }, modifier = Modifier.fillMaxWidth().height(36.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error), contentPadding = PaddingValues(horizontal = 8.dp)) {
            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)); Text("Hapus Frame", fontSize = 12.sp)
        }
    }
}

@Composable
private fun SlotSection(uiState: EditorUiState, viewModel: LayoutEditorViewModel, canvasW: Int, canvasH: Int) {
    val slotId = uiState.selectedSlotId ?: return
    val slot = uiState.slots.find { it.id == slotId } ?: return

    SectionLabel("Slot #${slotId + 1}")

    // Nomor jepretan
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF2A2A2A))) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Jepretan ke-", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
            Text("Auto = urutan slot, atau pilih jepretan tertentu", color = Color.White.copy(alpha = 0.4f), fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(selected = slot.captureIndex < 0, onClick = { viewModel.updateSlotCaptureIndex(slotId, -1) },
                    label = { Text("Auto", fontSize = 11.sp) }, modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlue, selectedLabelColor = Color.White))
                (0 until uiState.captureCount).forEach { idx ->
                    FilterChip(selected = slot.captureIndex == idx, onClick = { viewModel.updateSlotCaptureIndex(slotId, idx) },
                        label = { Text("${idx + 1}", fontSize = 11.sp) }, modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SecondaryBlue, selectedLabelColor = Color.White))
                }
            }
        }
    }

    // Posisi dan ukuran
    SliderControl("Posisi X: ${(slot.x * 100).toInt()}%", slot.x, 0f..1f) { viewModel.updateSlotPosition(slotId, it, slot.y) }
    SliderControl("Posisi Y: ${(slot.y * 100).toInt()}%", slot.y, 0f..1f) { viewModel.updateSlotPosition(slotId, slot.x, it) }

    // Scale — ratio 3:2 (lebar:tinggi), tinggi otomatis = lebar * canvasW / (1.5 * canvasH)
    val scaleW = slot.width
    SliderControl("Skala: ${(scaleW * 100).toInt()}%", scaleW, 0.05f..1f) {
        // Ratio 3:2 dalam pixel: (it * canvasW) / (newH * canvasH) = 3/2
        // newH = (it * canvasW * 2) / (canvasH * 3)
        val newH = (it * canvasW * 2f / (canvasH * 3f)).coerceIn(0.05f, 1f)
        viewModel.updateSlotSize(slotId, it, newH)
    }
    Text("Ratio 3:2 otomatis", color = Color.White.copy(alpha = 0.4f), fontSize = 10.sp)

    SliderControl("Rotasi: ${slot.rotation.toInt()}°", slot.rotation, -45f..45f) { viewModel.updateSlotRotation(slotId, it) }

    // Alignment
    SectionLabel("Alignment")
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF2A2A2A))) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // Horizontal alignment
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                AlignButton(Icons.Default.AlignHorizontalLeft, "Kiri") { viewModel.alignSlot(slotId, "left") }
                AlignButton(Icons.Default.AlignHorizontalCenter, "Tengah H") { viewModel.alignSlot(slotId, "center_h") }
                AlignButton(Icons.Default.AlignHorizontalRight, "Kanan") { viewModel.alignSlot(slotId, "right") }
            }
            // Vertical alignment
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                AlignButton(Icons.Default.AlignVerticalTop, "Atas") { viewModel.alignSlot(slotId, "top") }
                AlignButton(Icons.Default.AlignVerticalCenter, "Tengah V") { viewModel.alignSlot(slotId, "center_v") }
                AlignButton(Icons.Default.AlignVerticalBottom, "Bawah") { viewModel.alignSlot(slotId, "bottom") }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // Duplikat
        OutlinedButton(
            onClick = { viewModel.duplicateSlot(slotId) },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = SecondaryBlue)
        ) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Duplikat", fontSize = 12.sp)
        }
        // Hapus
        Button(
            onClick = { viewModel.deleteSlot(slotId) },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) {
            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Hapus", fontSize = 12.sp)
        }
    }
}

@Composable
fun CanvasEditor(
    slots: List<PhotoSlot>,
    selectedSlotId: Int?,
    frameOverlay: FrameOverlay?,
    isFrameSelected: Boolean,
    frameOnTop: Boolean,
    canvasRatioW: Float,
    canvasRatioH: Float,
    onSlotSelected: (Int) -> Unit,
    onSlotMoved: (Int, Float, Float) -> Unit,
    onToggleSlotLock: (Int) -> Unit,
    onFrameSelected: () -> Unit,
    onFrameMoved: (Float, Float) -> Unit,
    onToggleFrameLock: () -> Unit,
) {
    var canvasSizePx by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val ratio = canvasRatioW / canvasRatioH

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val maxW = constraints.maxWidth.toFloat()
        val maxH = constraints.maxHeight.toFloat()
        val canvasW = if (maxW / ratio <= maxH) maxW else maxH * ratio
        val canvasH = if (maxW / ratio <= maxH) maxW / ratio else maxH

        Box(
            modifier = Modifier
                .size(width = with(density) { canvasW.toDp() }, height = with(density) { canvasH.toDp() })
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF2A2A2A))
                .border(2.dp, PrimaryBlue.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .onSizeChanged { canvasSizePx = it }
        ) {
            if (canvasSizePx.width > 0 && canvasSizePx.height > 0) {
                // Render berdasarkan urutan list — index 0 = bawah, index terakhir = atas
                if (frameOnTop) {
                    SlotsLayer(slots, selectedSlotId, canvasSizePx, density, onSlotSelected, onSlotMoved, onToggleSlotLock)
                    frameOverlay?.let { FrameLayer(it, isFrameSelected, canvasSizePx, density, onFrameSelected, onFrameMoved, onToggleFrameLock) }
                } else {
                    frameOverlay?.let { FrameLayer(it, isFrameSelected, canvasSizePx, density, onFrameSelected, onFrameMoved, onToggleFrameLock) }
                    SlotsLayer(slots, selectedSlotId, canvasSizePx, density, onSlotSelected, onSlotMoved, onToggleSlotLock)
                }
            }
        }
    }
}

@Composable
private fun SlotsLayer(
    slots: List<PhotoSlot>, selectedSlotId: Int?, canvasSizePx: IntSize, density: Density,
    onSlotSelected: (Int) -> Unit,
    onSlotMoved: (Int, Float, Float) -> Unit,
    onToggleLock: (Int) -> Unit,
) {
    // Render dari zIndex terkecil ke terbesar (bawah ke atas)
    val sorted = slots.sortedBy { it.zIndex }
    sorted.forEach { slot ->
        val isSelected = slot.id == selectedSlotId
        val sxPx = slot.x * canvasSizePx.width
        val syPx = slot.y * canvasSizePx.height
        val swPx = slot.width * canvasSizePx.width
        val shPx = slot.height * canvasSizePx.height
        var drag by remember(slot.id, selectedSlotId) { mutableStateOf(Offset.Zero) }
        val captureLabel = if (slot.captureIndex >= 0) "#${slot.captureIndex + 1}" else "${slot.id + 1}"

        Box(
            modifier = Modifier
                .offset(x = with(density) { (sxPx + drag.x).toDp() }, y = with(density) { (syPx + drag.y).toDp() })
                .size(width = with(density) { swPx.toDp() }, height = with(density) { shPx.toDp() })
                .clip(RoundedCornerShape(4.dp))
                .background(if (isSelected) PrimaryBlue.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.15f))
                .border(if (isSelected) 2.dp else 1.dp, if (isSelected) PrimaryBlue else Color.White.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                .clickable { onSlotSelected(slot.id) },
            contentAlignment = Alignment.Center
        ) {
            Text(captureLabel, color = Color.White.copy(alpha = 0.9f), fontSize = 18.sp, fontWeight = FontWeight.Bold)

            if (isSelected) {
                // Lock button — pojok kiri atas
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(22.dp)
                        .background(if (slot.isLocked) Color(0xFFE53935) else Color(0xFF424242), RoundedCornerShape(bottomEnd = 6.dp))
                        .clickable { onToggleLock(slot.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(if (slot.isLocked) Icons.Default.Lock else Icons.Default.LockOpen, contentDescription = "Lock", tint = Color.White, modifier = Modifier.size(12.dp))
                }

                // Drag handle dihapus — posisi diatur via slider X & Y di panel kiri
            }
        }
    }
}

@Composable
private fun FrameLayer(
    frame: FrameOverlay, isFrameSelected: Boolean, canvasSizePx: IntSize, density: Density,
    onFrameSelected: () -> Unit, onFrameMoved: (Float, Float) -> Unit, onToggleLock: () -> Unit,
) {
    val fxPx = frame.x * canvasSizePx.width
    val fyPx = frame.y * canvasSizePx.height
    val fwPx = frame.width * canvasSizePx.width
    val fhPx = frame.height * canvasSizePx.height
    var drag by remember(frame.uri) { mutableStateOf(Offset.Zero) }
    Box(
        modifier = Modifier
            .offset(x = with(density) { (fxPx + drag.x).toDp() }, y = with(density) { (fyPx + drag.y).toDp() })
            .size(width = with(density) { fwPx.toDp() }, height = with(density) { fhPx.toDp() })
            .alpha(frame.opacity)
            .border(if (isFrameSelected) 2.dp else 0.dp, if (isFrameSelected) Color.Yellow else Color.Transparent, RoundedCornerShape(4.dp))
            .pointerInput(frame.uri, frame.isLocked) {
                detectDragGestures(
                    onDragStart = { onFrameSelected() },
                    onDrag = { c, d -> c.consume(); if (!frame.isLocked) drag += d },
                    onDragEnd = {
                        if (!frame.isLocked) onFrameMoved((fxPx + drag.x) / canvasSizePx.width, (fyPx + drag.y) / canvasSizePx.height)
                        drag = Offset.Zero
                    },
                    onDragCancel = { drag = Offset.Zero }
                )
            }
    ) {
        AsyncImage(model = Uri.parse(frame.uri), contentDescription = "Frame", contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
        if (isFrameSelected) {
            // Label FRAME
            Box(modifier = Modifier.align(Alignment.TopStart).padding(4.dp).background(Color.Yellow.copy(alpha = 0.9f), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                Text("FRAME", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            // Lock button pojok kanan atas
            Box(
                modifier = Modifier.align(Alignment.TopEnd).size(24.dp)
                    .background(if (frame.isLocked) Color(0xFFE53935) else Color(0xFF424242), RoundedCornerShape(bottomStart = 6.dp))
                    .clickable { onToggleLock() },
                contentAlignment = Alignment.Center
            ) {
                Icon(if (frame.isLocked) Icons.Default.Lock else Icons.Default.LockOpen, contentDescription = "Lock frame", tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun RowScope.AlignButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.weight(1f).height(40.dp),
        shape = RoundedCornerShape(6.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
        contentPadding = PaddingValues(4.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(14.dp))
            Text(label, fontSize = 8.sp, maxLines = 1)
        }
    }
}

@Composable
private fun SliderControl(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onValueChange: (Float) -> Unit) {
    Text(label, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
    Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onValueChange, valueRange = range,
        modifier = Modifier.fillMaxWidth(), colors = SliderDefaults.colors(thumbColor = PrimaryBlue, activeTrackColor = PrimaryBlue))
}

@Composable
private fun PixelInput(label: String, value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(value = value, onValueChange = onValueChange,
        label = { Text("$label (px)", fontSize = 10.sp) }, modifier = modifier, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White,
            focusedBorderColor = PrimaryBlue, unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
            focusedLabelColor = Color.White.copy(alpha = 0.7f), unfocusedLabelColor = Color.White.copy(alpha = 0.4f)))
}

@Composable
private fun SlotLayerItem(
    slot: PhotoSlot,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleLock: () -> Unit,
) {
    val captureLabel = if (slot.captureIndex >= 0) "Jepretan #${slot.captureIndex + 1}" else "Slot ${slot.id + 1} (auto)"
    Row(
        modifier = Modifier.fillMaxWidth()
            .background(
                if (isSelected) PrimaryBlue.copy(alpha = 0.25f) else PrimaryBlue.copy(alpha = 0.1f),
                RoundedCornerShape(6.dp)
            )
            .border(if (isSelected) 1.dp else 0.dp, PrimaryBlue.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .clickable { onSelect() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(8.dp).background(PrimaryBlue, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("Slot ${slot.id + 1}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(captureLabel, color = Color.White.copy(alpha = 0.5f), fontSize = 9.sp)
        }
        IconButton(onClick = onToggleLock, modifier = Modifier.size(24.dp)) {
            Icon(if (slot.isLocked) Icons.Default.Lock else Icons.Default.LockOpen, contentDescription = "Lock",
                tint = if (slot.isLocked) Color(0xFFE53935) else Color.White.copy(alpha = 0.4f), modifier = Modifier.size(14.dp))
        }
        IconButton(onClick = onMoveUp, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Up", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
        }
        IconButton(onClick = onMoveDown, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Down", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun FrameLayerItem(isLocked: Boolean, onToggleLock: () -> Unit, onMoveUp: (() -> Unit)? = null, onMoveDown: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .background(Color.Yellow.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
            .border(1.dp, Color.Yellow.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(8.dp).background(Color.Yellow.copy(alpha = 0.8f), RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(6.dp))
        Text("Frame PNG", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        IconButton(onClick = onToggleLock, modifier = Modifier.size(24.dp)) {
            Icon(if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen, contentDescription = "Lock",
                tint = if (isLocked) Color(0xFFE53935) else Color.White.copy(alpha = 0.4f), modifier = Modifier.size(14.dp))
        }
        IconButton(onClick = { onMoveUp?.invoke() }, enabled = onMoveUp != null, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Up",
                tint = if (onMoveUp != null) Color.White.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.2f),
                modifier = Modifier.size(16.dp))
        }
        IconButton(onClick = { onMoveDown?.invoke() }, enabled = onMoveDown != null, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Down",
                tint = if (onMoveDown != null) Color.White.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.2f),
                modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun LayerItem(label: String, isTop: Boolean, color: Color, isLocked: Boolean, onMoveUp: () -> Unit, onMoveDown: () -> Unit, onToggleLock: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().background(color.copy(alpha = 0.15f), RoundedCornerShape(6.dp)).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).background(color, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(8.dp))
        Text(label, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
        if (isTop) Text("ATAS", color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        IconButton(onClick = onToggleLock, modifier = Modifier.size(28.dp)) {
            Icon(if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen, contentDescription = "Lock", tint = if (isLocked) Color(0xFFE53935) else Color.White.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
        }
        IconButton(onClick = onMoveUp, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Up", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp)) }
        IconButton(onClick = onMoveDown, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Down", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp)) }
    }
}
