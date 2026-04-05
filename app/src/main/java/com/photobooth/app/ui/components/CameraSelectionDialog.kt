package com.photobooth.app.ui.components

import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.photobooth.app.ui.theme.PrimaryBlue
import com.photobooth.app.ui.theme.SecondaryBlue

data class CameraOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val type: CameraType,
    val usbDevice: UsbDevice? = null
)

enum class CameraType {
    FRONT, BACK, UVC
}

/**
 * Modal dialog untuk memilih kamera saat startup.
 * Deteksi otomatis kamera internal dan USB eksternal.
 */
@Composable
fun CameraSelectionDialog(
    onCameraSelected: (CameraOption) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    // Detect available cameras
    val cameraOptions = remember {
        val options = mutableListOf<CameraOption>()

        // Internal cameras
        try {
            val cameraManager = context.getSystemService(android.hardware.camera2.CameraManager::class.java)
            cameraManager.cameraIdList.forEach { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val facing = chars.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING)
                when (facing) {
                    android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK -> {
                        options.add(CameraOption("back", "Kamera Belakang", "Kamera internal tablet", CameraType.BACK))
                    }
                    android.hardware.camera2.CameraCharacteristics.LENS_FACING_FRONT -> {
                        options.add(CameraOption("front", "Kamera Depan", "Kamera selfie tablet", CameraType.FRONT))
                    }
                }
            }
        } catch (e: Exception) { /* ignore */ }

        // USB/UVC devices
        try {
            val usbManager = context.getSystemService(android.content.Context.USB_SERVICE) as UsbManager
            usbManager.deviceList.values.forEach { device ->
                // Check if it's likely a camera (class 0x0E=Video, 0xEF=Composite, or interface check)
                var isCamera = device.deviceClass == 0x0E
                if (!isCamera) {
                    for (i in 0 until device.interfaceCount) {
                        if (device.getInterface(i).interfaceClass == 0x0E) {
                            isCamera = true
                            break
                        }
                    }
                }
                if (isCamera) {
                    val name = device.productName ?: "USB Camera"
                    val manufacturer = device.manufacturerName ?: "Unknown"
                    options.add(
                        CameraOption(
                            id = "usb_${device.deviceId}",
                            label = name,
                            subtitle = "$manufacturer • USB",
                            type = CameraType.UVC,
                            usbDevice = device
                        )
                    )
                }
            }
        } catch (e: Exception) { /* ignore */ }

        options
    }

    val uvcCount = cameraOptions.count { it.type == CameraType.UVC }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF1A1B2E)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header icon
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(
                            brush = Brush.linearGradient(listOf(PrimaryBlue, SecondaryBlue)),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Title
                Text(
                    "Pilih Kamera",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Pilih sumber kamera yang akan digunakan untuk sesi ini",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Camera options list
                if (cameraOptions.isEmpty()) {
                    Text(
                        "Tidak ada kamera terdeteksi",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 14.sp
                    )
                } else {
                    cameraOptions.forEach { option ->
                        CameraOptionCard(option = option, onClick = { onCameraSelected(option) })
                    }
                }

                // USB streaming hint
                if (uvcCount == 0) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2A2530))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = Color(0xFFFFB74D),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Untuk kamera eksternal: aktifkan USB Streaming di menu Network kamera Sony, lalu colok USB.",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }

                // Skip button
                TextButton(onClick = onDismiss) {
                    Text(
                        "Lewati — gunakan pengaturan sebelumnya",
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraOptionCard(option: CameraOption, onClick: () -> Unit) {
    val isUvc = option.type == CameraType.UVC
    val borderColor = if (isUvc) PrimaryBlue else Color.White.copy(alpha = 0.1f)
    val bgColor = if (isUvc) PrimaryBlue.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(1.dp, borderColor, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        color = when (option.type) {
                            CameraType.UVC -> PrimaryBlue.copy(alpha = 0.3f)
                            CameraType.FRONT -> Color(0xFF4CAF50).copy(alpha = 0.2f)
                            CameraType.BACK -> Color(0xFFFF9800).copy(alpha = 0.2f)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (option.type) {
                        CameraType.UVC -> Icons.Default.Usb
                        CameraType.FRONT -> Icons.Default.CameraFront
                        CameraType.BACK -> Icons.Default.CameraRear
                    },
                    contentDescription = null,
                    tint = when (option.type) {
                        CameraType.UVC -> PrimaryBlue
                        CameraType.FRONT -> Color(0xFF4CAF50)
                        CameraType.BACK -> Color(0xFFFF9800)
                    },
                    modifier = Modifier.size(22.dp)
                )
            }

            // Text
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    option.label,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    option.subtitle,
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 12.sp
                )
            }

            // Arrow
            Icon(
                Icons.Default.ArrowForward,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.3f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
