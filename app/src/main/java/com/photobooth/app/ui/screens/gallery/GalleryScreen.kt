package com.photobooth.app.ui.screens.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.photobooth.app.data.model.MediaItem
import com.photobooth.app.ui.theme.PrimaryBlue
import com.photobooth.app.ui.theme.SurfaceDark
import com.photobooth.app.ui.theme.SurfaceVariant
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GalleryScreen(
    onBack: () -> Unit,
    viewModel: GalleryViewModel = hiltViewModel()
) {
    val groups by viewModel.mediaGroups.collectAsState()
    val ungrouped by viewModel.ungroupedItems.collectAsState()
    var previewPath by remember { mutableStateOf<String?>(null) }
    var savedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }

    // Fullscreen preview
    previewPath?.let { path ->
        Dialog(
            onDismissRequest = { previewPath = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = path,
                    contentDescription = "Preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().clickable { previewPath = null }
                )
                // Tombol di atas
                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { previewPath = null }) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            val saved = viewModel.saveToGallery(path)
                            if (saved) savedPaths = savedPaths + path
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (path in savedPaths) Color(0xFF4CAF50) else Color.White
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (path in savedPaths) "Tersimpan!" else "Simpan ke HP", fontSize = 13.sp)
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth().background(SurfaceDark).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text("Gallery", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp))
            Spacer(modifier = Modifier.weight(1f))
            Text("${groups.size + ungrouped.size} sesi", color = Color.White.copy(alpha = 0.6f),
                fontSize = 14.sp, modifier = Modifier.padding(end = 16.dp))
        }

        if (groups.isEmpty() && ungrouped.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Belum ada foto.\nAyo ambil foto dulu! 📷",
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Group items
                items(groups, key = { it.groupId }) { group ->
                    GroupCard(
                        group = group,
                        onPreview = { previewPath = it },
                        onDelete = { viewModel.deleteGroup(group.groupId) }
                    )
                }

                // Ungrouped items (data lama)
                if (ungrouped.isNotEmpty()) {
                    item {
                        Text("Foto Lama", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp,
                            modifier = Modifier.padding(top = 8.dp))
                    }
                    items(ungrouped, key = { it.id }) { item ->
                        SinglePhotoCard(
                            item = item,
                            onPreview = { previewPath = item.filePath },
                            onDelete = { viewModel.deleteItem(item.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupCard(group: MediaGroup, onPreview: (String) -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(group.createdAt))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Sesi ${dateStr}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("${group.rawPhotos.size} foto asli + 1 hasil", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                }
                IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
            }

            // Hasil collage (besar)
            Box(
                modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(8.dp))
                    .background(Color.DarkGray).clickable { onPreview(group.result.filePath) }
            ) {
                AsyncImage(
                    model = group.result.filePath,
                    contentDescription = "Hasil",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                        .background(PrimaryBlue.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("Hasil", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Foto asli (scroll horizontal)
            if (group.rawPhotos.isNotEmpty()) {
                Text("Foto Asli", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(group.rawPhotos, key = { it.id }) { raw ->
                        Box(
                            modifier = Modifier.size(90.dp).clip(RoundedCornerShape(6.dp))
                                .background(Color.DarkGray).clickable { onPreview(raw.filePath) }
                        ) {
                            AsyncImage(
                                model = raw.filePath,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus sesi ini?") },
            text = { Text("Semua foto dalam sesi ini akan dihapus.") },
            confirmButton = {
                TextButton(onClick = { onDelete(); showDeleteDialog = false }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SinglePhotoCard(item: MediaItem, onPreview: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(8.dp))
            .background(Color.DarkGray).clickable { onPreview() }
    ) {
        AsyncImage(model = item.filePath, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.align(Alignment.TopEnd)) {
            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
        }
    }
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus foto?") },
            confirmButton = {
                TextButton(onClick = { onDelete(); showDeleteDialog = false }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Batal") } }
        )
    }
}
