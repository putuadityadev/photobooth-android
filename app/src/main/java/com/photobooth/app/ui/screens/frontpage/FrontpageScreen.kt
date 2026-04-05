package com.photobooth.app.ui.screens.frontpage

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.photobooth.app.data.model.BoothSession
import com.photobooth.app.data.model.CaptureMode
import com.photobooth.app.data.model.SessionFeature
import com.photobooth.app.data.model.activeFeatures
import com.photobooth.app.ui.components.CameraPreview
import com.photobooth.app.ui.components.CameraSelectionDialog
import com.photobooth.app.ui.components.CameraType
import com.photobooth.app.ui.theme.PrimaryBlue
import com.photobooth.app.ui.theme.SecondaryBlue

@Composable
fun FrontpageScreen(
    onStartCapture: (sessionId: String, mode: CaptureMode) -> Unit,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: FrontpageViewModel = hiltViewModel()
) {
    val sessions by viewModel.sessions.collectAsState()
    val selectedSession by viewModel.selectedSession.collectAsState()
    val appSettings by viewModel.appSettings.collectAsState()

    // Show camera selection dialog on first launch
    var showCameraDialog by remember { mutableStateOf(true) }
    var selectedCameraLabel by remember { mutableStateOf<String?>(null) }

    val cameraSelector = when (appSettings?.cameraSource) {
        "front" -> androidx.camera.core.CameraSelector.DEFAULT_FRONT_CAMERA
        "back" -> androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA
        else -> null // UVC or loading — no CameraX preview
    }

    // Back handler — jika sudah pilih session, kembali ke daftar session
    BackHandler(enabled = selectedSession != null) {
        viewModel.clearSelectedSession()
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Camera preview (only for internal cameras, NOT UVC)
        if (cameraSelector != null) {
            CameraPreview(modifier = Modifier.fillMaxSize(), cameraSelector = cameraSelector)
        }

        // Gradient overlay
        Box(modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(colors = listOf(Color.Black.copy(alpha = 0.4f), Color.Transparent, Color.Black.copy(alpha = 0.9f)))
        ))

        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp).align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedSession != null) {
                IconButton(onClick = { viewModel.clearSelectedSession() }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
            } else {
                Text("📷 Photobooth", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // Camera switch button
                IconButton(onClick = { showCameraDialog = true }) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Switch Camera", tint = Color.White)
                }
                IconButton(onClick = onOpenGallery) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", tint = Color.White)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                }
            }
        }

        // Active camera indicator
        selectedCameraLabel?.let { label ->
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = PrimaryBlue.copy(alpha = 0.8f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.Videocam,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        // Content area
        AnimatedContent(
            targetState = selectedSession,
            modifier = Modifier.align(Alignment.BottomCenter),
            transitionSpec = { slideInVertically { it } togetherWith slideOutVertically { it } }
        ) { session ->
            if (session == null) {
                SessionListPanel(
                    sessions = sessions,
                    onSelectSession = { viewModel.selectSession(it) }
                )
            } else {
                val features = viewModel.getActiveFeatures(session)
                FeaturePanel(
                    session = session,
                    features = features,
                    onStartCapture = { feature -> onStartCapture(feature.sessionId, feature.mode) }
                )
            }
        }

        // Camera selection dialog
        if (showCameraDialog) {
            CameraSelectionDialog(
                onCameraSelected = { option ->
                    showCameraDialog = false
                    selectedCameraLabel = option.label

                    // Save to settings
                    when (option.type) {
                        CameraType.FRONT -> viewModel.updateCameraSource("front", null)
                        CameraType.BACK -> viewModel.updateCameraSource("back", null)
                        CameraType.UVC -> viewModel.updateCameraSource("uvc", option.id)
                    }
                },
                onDismiss = { showCameraDialog = false }
            )
        }
    }
}

@Composable
private fun SessionListPanel(
    sessions: List<BoothSession>,
    onSelectSession: (BoothSession) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (sessions.isEmpty()) {
            Text(
                "Belum ada session.\nBuat session di Settings.",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
        } else {
            Text("Pilih Session", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(sessions, key = { it.id }) { session ->
                    SessionCard(session = session, onClick = { onSelectSession(session) })
                }
            }
        }
    }
}

@Composable
private fun SessionCard(session: BoothSession, onClick: () -> Unit) {
    Card(
        modifier = Modifier.width(160.dp).clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PrimaryBlue.copy(alpha = 0.85f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
            Text(session.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center)
            if (session.clientName.isNotBlank()) {
                Text(session.clientName, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp, textAlign = TextAlign.Center)
            }
            val featureCount = session.activeFeatures().size
            Text("$featureCount fitur aktif", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
        }
    }
}

@Composable
private fun FeaturePanel(
    session: BoothSession,
    features: List<SessionFeature>,
    onStartCapture: (SessionFeature) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(session.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            if (session.clientName.isNotBlank()) {
                Text("Halo, ${session.clientName}! 👋", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
            }
        }

        if (features.isEmpty()) {
            Text("Tidak ada fitur aktif di session ini.", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth()
            ) {
                features.forEach { feature ->
                    FeatureButton(feature = feature, onClick = { onStartCapture(feature) })
                }
            }
        }
    }
}

@Composable
private fun FeatureButton(feature: SessionFeature, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.height(80.dp).widthIn(min = 110.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue.copy(alpha = 0.9f)),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = when (feature.mode) {
                    CaptureMode.IMAGE -> Icons.Default.PhotoCamera
                    CaptureMode.COLLAGE -> Icons.Default.GridView
                    CaptureMode.ANIMATION -> Icons.Default.Animation
                    CaptureMode.VIDEO -> Icons.Default.Videocam
                },
                contentDescription = feature.label,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(feature.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
