package com.photobooth.app.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.photobooth.app.data.model.BoothSession
import com.photobooth.app.data.model.PhotoTemplate
import com.photobooth.app.ui.theme.PrimaryBlue
import com.photobooth.app.ui.theme.SecondaryBlue
import com.photobooth.app.ui.theme.SurfaceDark
import com.photobooth.app.ui.theme.SurfaceVariant

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenLayoutEditor: (templateId: String) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val sessions by viewModel.sessions.collectAsState()
    val templates by viewModel.templates.collectAsState()
    val appSettings by viewModel.appSettings.collectAsState()

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0D0D0D))) {
        Row(
            modifier = Modifier.fillMaxWidth().background(SurfaceDark).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White) }
            Text("Settings", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

            // ── Template Section ──────────────────────────────────────────────
            item {
                SectionHeader("Template Layout Foto")
            }
            items(templates, key = { "template_${it.id}" }) { template ->
                TemplateCard(
                    template = template,
                    onEditLayout = { onOpenLayoutEditor(template.id) },
                    onDelete = { viewModel.deleteTemplate(template.id) }
                )
            }
            item {
                OutlinedButton(
                    onClick = { viewModel.createNewTemplate() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Tambah Template")
                }
            }

            item { HorizontalDivider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 4.dp)) }

            // ── Session Section ───────────────────────────────────────────────
            item { SectionHeader("Sesi Pemotretan") }
            items(sessions, key = { "session_${it.id}" }) { session ->
                SessionCard(
                    session = session,
                    templates = templates,
                    onUpdateName = { viewModel.updateSessionName(session.id, it) },
                    onUpdateClient = { viewModel.updateClientName(session.id, it) },
                    onSelectTemplate = { viewModel.updateSessionTemplate(session.id, it) },
                    onToggleFeature = { feature, enabled -> viewModel.toggleFeature(session.id, feature, enabled) },
                    onDelete = { viewModel.deleteSession(session.id) }
                )
            }
            item {
                OutlinedButton(
                    onClick = { viewModel.createNewSession() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Tambah Sesi")
                }
            }

            item { HorizontalDivider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 4.dp)) }

            // ── Camera Settings ───────────────────────────────────────────────
            item { SectionHeader("Pengaturan Kamera") }
            item {
                CameraSourceSelector(
                    appSettings = appSettings,
                    onSelectSource = { viewModel.setCameraSource(it) },
                    onSelectExternalId = { viewModel.setExternalCameraId(it) }
                )
            }
            item {
                SettingItem("Mirror Preview", "Balik preview kamera secara horizontal",
                    appSettings.mirrorPreview) { viewModel.setMirrorPreview(it) }
            }
            item {
                SettingItem("Tampilkan Galeri", "Tampilkan tombol galeri di halaman utama",
                    appSettings.showGalleryOnFrontpage) { viewModel.setShowGallery(it) }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(title, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 4.dp))
}

@Composable
private fun TemplateCard(template: PhotoTemplate, onEditLayout: () -> Unit, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.GridView, contentDescription = null, tint = SecondaryBlue, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(template.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("${template.captureCount} foto · ${template.canvasWidth}×${template.canvasHeight}px",
                    color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            }
            IconButton(onClick = onEditLayout) {
                Icon(Icons.Default.Edit, contentDescription = "Edit Layout", tint = PrimaryBlue)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun SessionCard(
    session: BoothSession,
    templates: List<PhotoTemplate>,
    onUpdateName: (String) -> Unit,
    onUpdateClient: (String) -> Unit,
    onSelectTemplate: (String?) -> Unit,
    onToggleFeature: (String, Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var nameText by remember(session.id) { mutableStateOf(session.name) }
    var clientText by remember(session.id) { mutableStateOf(session.clientName) }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(session.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                    if (session.clientName.isNotBlank()) {
                        Text(session.clientName, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                    }
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null, tint = Color.White)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }

            if (expanded) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                // Nama sesi
                OutlinedTextField(value = nameText, onValueChange = { nameText = it },
                    label = { Text("Nama Sesi", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { onUpdateName(nameText) }) {
                            Icon(Icons.Default.Check, contentDescription = "Save", tint = PrimaryBlue)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = PrimaryBlue, unfocusedBorderColor = Color.White.copy(alpha = 0.3f)))

                // Nama client
                OutlinedTextField(value = clientText, onValueChange = { clientText = it },
                    label = { Text("Nama Client", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { onUpdateClient(clientText) }) {
                            Icon(Icons.Default.Check, contentDescription = "Save", tint = PrimaryBlue)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = PrimaryBlue, unfocusedBorderColor = Color.White.copy(alpha = 0.3f)))

                // Pilih template
                Text("Template Layout", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                if (templates.isEmpty()) {
                    Text("Belum ada template. Buat template dulu.", color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = session.templateId == null, onClick = { onSelectTemplate(null) },
                            label = { Text("Default", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlue, selectedLabelColor = Color.White))
                        templates.forEach { template ->
                            FilterChip(selected = session.templateId == template.id, onClick = { onSelectTemplate(template.id) },
                                label = { Text(template.name, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlue, selectedLabelColor = Color.White))
                        }
                    }
                }

                // Toggle fitur
                Text("Fitur Aktif", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FeatureToggle("Foto Collage", session.enableCollage) { onToggleFeature("collage", it) }
                    FeatureToggle("GIF dari Collage", session.enableGif) { onToggleFeature("gif", it) }
                    FeatureToggle("Boomerang (Video)", session.enableBoomerang) { onToggleFeature("boomerang", it) }
                    FeatureToggle("Foto Tunggal", session.enableSinglePhoto) { onToggleFeature("photo", it) }
                }
            }
        }
    }
}

@Composable
private fun FeatureToggle(label: String, enabled: Boolean, onToggle: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = enabled, onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryBlue))
    }
}

@Composable
private fun CameraSourceSelector(
    appSettings: AppSettings,
    onSelectSource: (String) -> Unit,
    onSelectExternalId: (String) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    // Deteksi kamera internal via Camera2 API
    val cameraManager = remember {
        context.getSystemService(android.content.Context.CAMERA_SERVICE) as android.hardware.camera2.CameraManager
    }
    val availableCameras = remember {
        try {
            cameraManager.cameraIdList.map { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val facing = chars.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING)
                val label = when (facing) {
                    android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK -> "Kamera Belakang (ID: $id)"
                    android.hardware.camera2.CameraCharacteristics.LENS_FACING_FRONT -> "Kamera Depan (ID: $id)"
                    android.hardware.camera2.CameraCharacteristics.LENS_FACING_EXTERNAL -> "Kamera Eksternal (ID: $id)"
                    else -> "Kamera $id"
                }
                val source = when (facing) {
                    android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK -> "back"
                    android.hardware.camera2.CameraCharacteristics.LENS_FACING_FRONT -> "front"
                    else -> "external"
                }
                Triple(id, label, source)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    // Deteksi USB devices (UVC cameras) via UsbManager
    var usbDeviceRefreshKey by remember { mutableIntStateOf(0) }
    val usbDevices = remember(usbDeviceRefreshKey) {
        try {
            val usbManager = context.getSystemService(android.content.Context.USB_SERVICE) as android.hardware.usb.UsbManager
            usbManager.deviceList.values.filter { device ->
                // Check device class = 0x0E (Video) or 0x06 (Still Image)
                if (device.deviceClass == 0x0E || device.deviceClass == 0x06) return@filter true
                // Check interface class
                for (i in 0 until device.interfaceCount) {
                    val ifaceClass = device.getInterface(i).interfaceClass
                    if (ifaceClass == 0x0E || ifaceClass == 0x06 || ifaceClass == 0xFF) return@filter true
                }
                false
            }.toList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    // Deteksi semua USB devices (untuk debug)
    val allUsbDevices = remember(usbDeviceRefreshKey) {
        try {
            val usbManager = context.getSystemService(android.content.Context.USB_SERVICE) as android.hardware.usb.UsbManager
            usbManager.deviceList.values.toList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sumber Kamera", color = Color.White, fontWeight = FontWeight.SemiBold)
            Text("Pilih kamera yang akan digunakan untuk capture",
                color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)

            // ── Kamera Internal ──────────────────────────────────
            Text("📱 Kamera Internal", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))

            availableCameras.forEach { (id, label, source) ->
                val isSelected = if (source == "external") {
                    appSettings.cameraSource == "external" && appSettings.externalCameraId == id
                } else {
                    appSettings.cameraSource == source
                }
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .background(
                            if (isSelected) PrimaryBlue.copy(alpha = 0.2f) else Color.Transparent,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            onSelectSource(source)
                            if (source == "external") onSelectExternalId(id)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = {
                            onSelectSource(source)
                            if (source == "external") onSelectExternalId(id)
                        },
                        colors = RadioButtonDefaults.colors(selectedColor = PrimaryBlue)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(label, color = Color.White, fontSize = 13.sp)
                }
            }

            // ── USB Kamera Eksternal ─────────────────────────────
            HorizontalDivider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🔌 Kamera USB Eksternal", color = Color.White.copy(alpha = 0.7f),
                    fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = { usbDeviceRefreshKey++ }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh",
                        tint = PrimaryBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Refresh", color = PrimaryBlue, fontSize = 11.sp)
                }
            }

            if (usbDevices.isNotEmpty()) {
                usbDevices.forEach { device ->
                    val manufacturer = device.manufacturerName ?: "Unknown"
                    val product = device.productName ?: "USB Camera"
                    val deviceLabel = "$manufacturer $product"
                    val deviceId = "usb_${device.deviceId}"
                    val isSelected = appSettings.cameraSource == "uvc" && appSettings.externalCameraId == deviceId

                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .background(
                                if (isSelected) PrimaryBlue.copy(alpha = 0.2f) else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                onSelectSource("uvc")
                                onSelectExternalId(deviceId)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                onSelectSource("uvc")
                                onSelectExternalId(deviceId)
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = PrimaryBlue)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(deviceLabel, color = Color.White, fontSize = 13.sp)
                            Text("VID: 0x${String.format("%04X", device.vendorId)} · PID: 0x${String.format("%04X", device.productId)}",
                                color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp)
                        }
                    }
                }
            } else {
                // Debug: tampilkan semua USB devices yang terhubung
                if (allUsbDevices.isNotEmpty()) {
                    Text("⚠️ USB device terdeteksi tapi bukan kamera UVC:",
                        color = Color(0xFFFFB74D), fontSize = 11.sp)
                    allUsbDevices.forEach { device ->
                        val manufacturer = device.manufacturerName ?: "?"
                        val product = device.productName ?: "?"
                        Text("  • $manufacturer $product (class: 0x${String.format("%02X", device.deviceClass)}, VID: 0x${String.format("%04X", device.vendorId)})",
                            color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp)
                        // Tampilkan interface classes untuk debug
                        for (i in 0 until device.interfaceCount) {
                            val iface = device.getInterface(i)
                            Text("    ↳ Interface $i: class=0x${String.format("%02X", iface.interfaceClass)} subclass=0x${String.format("%02X", iface.interfaceSubclass)}",
                                color = Color.White.copy(alpha = 0.4f), fontSize = 9.sp)
                        }
                    }
                } else {
                    Text("Tidak ada USB device terdeteksi. Pastikan kabel terhubung.",
                        color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                }
            }

            if (availableCameras.isEmpty() && usbDevices.isEmpty()) {
                Text("Tidak ada kamera terdeteksi", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
            }

            // Info Sony ZV-E10
            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
            Text("💡 Cara sambungkan Sony ZV-E10 / Canon M50II", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "1. Update firmware kamera ke versi terbaru\n" +
                "2. Di kamera Sony:\n" +
                "   • Putar dial ke mode VIDEO\n" +
                "   • MENU → Network → USB Streaming → ON\n" +
                "   • Layar kamera akan menampilkan 'USB Streaming: Standby'\n" +
                "   ⚠️ JANGAN gunakan 'PC Remote' — itu mode PTP, bukan UVC!\n" +
                "3. Di Canon: pilih mode 'Movie' lalu sambungkan USB\n" +
                "4. Sambungkan kabel USB-C ke tablet\n" +
                "5. Izinkan akses USB saat muncul dialog\n" +
                "6. Tekan tombol 'Refresh' di atas\n" +
                "7. Kamera akan muncul di daftar USB di atas\n\n" +
                "💡 Jika menu 'USB Streaming' tidak muncul:\n" +
                "   - Pastikan dial kamera di mode VIDEO\n" +
                "   - Matikan Bluetooth/Wi-Fi di kamera\n" +
                "   - Cek firmware sudah versi 2.0+",
                color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp
            )
        }
    }
}

@Composable
fun SettingItem(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryBlue))
        }
    }
}
