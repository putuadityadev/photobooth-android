package com.photobooth.app.ui.screens.capture

import android.Manifest
import android.view.ViewGroup
import android.graphics.SurfaceTexture
import android.view.TextureView
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import com.photobooth.app.data.model.CaptureMode
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.photobooth.app.ui.theme.PrimaryBlue
import com.photobooth.app.ui.theme.SecondaryBlue

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CaptureScreen(
    sessionId: String,
    captureMode: CaptureMode = CaptureMode.COLLAGE,
    onCaptureComplete: (mediaId: String) -> Unit,
    onBack: () -> Unit,
    viewModel: CaptureViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val cameraSource by viewModel.cameraSource.collectAsState()
    val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleX = -1f // mirror effect for selfie
            
            // Use PERFORMANCE mode for better compatibility
            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
        }
    }

    val textureView = remember {
        TextureView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            // Mirror logic can be applied using scaleX = -1f if needed
            scaleX = -1f
            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                    viewModel.uvcCameraHelper.setPreviewSurface(surface, width, height)
                }
                override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {}
                override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean = true
                override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
            }
        }
    }

    LaunchedEffect(sessionId) {
        viewModel.loadSession(sessionId, captureMode)
    }

    // Re-bind kamera setiap kali permission granted ATAU cameraSource berubah
    var isSurfaceReady by remember { mutableStateOf(false) }
    var boundCameraSource by remember { mutableStateOf<String?>(null) }
    
    LaunchedEffect(cameraPermission.status.isGranted, cameraSource, isSurfaceReady) {
        if (cameraPermission.status.isGranted && isSurfaceReady && boundCameraSource != cameraSource) {
            boundCameraSource = cameraSource
            viewModel.bindCamera(context, lifecycleOwner, previewView)
        } else if (!cameraPermission.status.isGranted) {
            cameraPermission.launchPermissionRequest()
        }
    }

    LaunchedEffect(uiState.resultMediaId) {
        uiState.resultMediaId?.let { onCaptureComplete(it) }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {

        // Camera preview langsung pakai AndroidView yang sama dengan imageCapture
        if (cameraPermission.status.isGranted) {
            if (cameraSource == "uvc") {
                AndroidView(
                    factory = { textureView },
                    modifier = Modifier.fillMaxSize(),
                    onRelease = { isSurfaceReady = false }
                )
            } else {
                AndroidView(
                    factory = { 
                        previewView.also {
                            // Mark surface ready only once when factory is called
                            it.post { isSurfaceReady = true }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    onRelease = { 
                        isSurfaceReady = false
                        boundCameraSource = null
                    }
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Camera permission required", color = Color.White)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { cameraPermission.launchPermissionRequest() }) {
                        Text("Grant Permission")
                    }
                }
            }
        }

        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            if (uiState.totalCaptures > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(uiState.totalCaptures) { index ->
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(
                                    color = when {
                                        index < uiState.currentCaptureIndex -> PrimaryBlue
                                        index == uiState.currentCaptureIndex -> Color.White
                                        else -> Color.White.copy(alpha = 0.3f)
                                    },
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(48.dp))
        }

        // Countdown
        AnimatedVisibility(
            visible = uiState.isCountingDown && uiState.countdown > 0,
            modifier = Modifier.align(Alignment.Center),
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut()
        ) {
            Text(
                text = uiState.countdown.toString(),
                color = SecondaryBlue,
                fontSize = 160.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        // Smile saat capture
        AnimatedVisibility(
            visible = uiState.isCountingDown && uiState.countdown == 0,
            modifier = Modifier.align(Alignment.Center),
            enter = scaleIn(),
            exit = scaleOut()
        ) {
            Text(text = "😃", fontSize = 120.sp)
        }

        // Error message
        uiState.error?.let { error ->
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 80.dp)
                    .background(Color.Red.copy(alpha = 0.8f), shape = MaterialTheme.shapes.medium)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(error, color = Color.White, fontSize = 14.sp)
            }
        }

        // Processing overlay
        if (uiState.isProcessing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = PrimaryBlue, modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Processing...", color = Color.White, fontSize = 18.sp)
                }
            }
        }

        // Capture button + caption
        if (!uiState.isCountingDown && !uiState.isProcessing) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Label mode
                val modeLabel = when (uiState.captureMode) {
                    CaptureMode.VIDEO -> "Boomerang — tahan diam, tekan untuk burst 6 foto"
                    CaptureMode.ANIMATION -> "GIF — ${uiState.totalCaptures} foto, countdown per foto"
                    CaptureMode.COLLAGE -> if (uiState.totalCaptures > 1) "Photo ${uiState.currentCaptureIndex + 1} of ${uiState.totalCaptures}" else ""
                    else -> ""
                }
                if (modeLabel.isNotBlank()) {
                    Text(modeLabel, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                }
                Button(
                    onClick = { viewModel.startCountdown() },
                    modifier = Modifier.size(80.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    contentPadding = PaddingValues(0.dp),
                    enabled = cameraPermission.status.isGranted
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(
                                when (uiState.captureMode) {
                                    CaptureMode.VIDEO -> Color(0xFFFF5722) // oranye untuk boomerang
                                    CaptureMode.ANIMATION -> Color(0xFF9C27B0) // ungu untuk GIF
                                    else -> PrimaryBlue
                                },
                                CircleShape
                            )
                    )
                }
            }
        }
    }
}
