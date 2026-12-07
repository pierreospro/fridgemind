package com.gardemanger.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.gardemanger.app.catalog.GroceryCatalog
import com.gardemanger.app.data.FoodItem
import com.gardemanger.app.scan.HttpScanApi
import com.gardemanger.app.scan.ScannedDraft
import com.gardemanger.app.scan.decodeScanBitmap
import com.gardemanger.app.scan.encodeScanJpeg
import com.gardemanger.app.ui.theme.SageGreen
import com.gardemanger.app.ui.theme.Cream
import com.gardemanger.app.ui.theme.Ink
import com.gardemanger.app.ui.theme.MutedGreen
import com.gardemanger.app.ui.theme.PaleSage
import com.gardemanger.app.ui.theme.Clay
import com.gardemanger.app.scan.parseScanResponse
import com.gardemanger.app.scan.toFoodItem
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ScanInventoryDialog(
    copy: Copy,
    onDismiss: () -> Unit,
    onAddItems: (List<FoodItem>) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf("receipt") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var drafts by remember { mutableStateOf<List<ScannedDraft>>(emptyList()) }
    var analysisJob by remember { mutableStateOf<Job?>(null) }
    val api = remember { HttpScanApi() }

    fun cancelAnalysis() {
        analysisJob?.cancel()
        analysisJob = null
    }

    fun analyze(file: File) {
        loading = true
        error = null
        drafts = emptyList()
        analysisJob = scope.launch {
            try {
                val prepared = withContext(Dispatchers.Default) {
                    val bitmap = decodeScanBitmap(file) ?: return@withContext null to false
                    try {
                        encodeScanJpeg(bitmap) to true
                    } finally {
                        bitmap.recycle()
                    }
                }
                val jpeg = prepared.first
                if (jpeg == null) {
                    error = if (prepared.second) copy.photoTooLarge else copy.photoUnreadable
                    return@launch
                }
                val response = api.analyze(mode, jpeg, fallback = copy.scanFailed, tooLarge = copy.photoTooLarge)
                val found = parseScanResponse(response, copy.french)
                drafts = found
                if (found.isEmpty()) error = copy.scanEmpty
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                // IllegalStateException carries a friendly, status-mapped API message;
                // anything else (connect, DNS, SSL) would leak raw technical text.
                error = failure.takeIf { it is IllegalStateException }?.message?.takeIf { it.isNotBlank() }
                    ?: copy.networkError
            } finally {
                loading = false
                analysisJob = null
                file.delete()
            }
        }
    }

    fun copyToScanFile(uri: Uri): File? {
        val dir = File(context.cacheDir, "scans").apply { mkdirs() }
        val file = File(dir, "scan.jpg")
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            file
        }.getOrNull()
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val file = File(context.cacheDir, "scans/scan.jpg")
        if (saved && file.isFile) analyze(file) else error = copy.noPhoto
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) {
            error = copy.noPhoto
            return@rememberLauncherForActivityResult
        }
        val file = copyToScanFile(uri)
        if (file == null) error = copy.photoUnreadable else analyze(file)
    }

    AlertDialog(
        onDismissRequest = {
            if (loading) cancelAnalysis()
            onDismiss()
        },
        title = { Text(copy.scanTitle, color = Ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(copy.scanBody, color = MutedGreen, fontSize = 13.sp, lineHeight = 18.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { mode = "receipt" }, enabled = !loading) {
                        Text(copy.receipt, color = if (mode == "receipt") SageGreen else MutedGreen, fontWeight = if (mode == "receipt") FontWeight.Bold else FontWeight.Normal)
                    }
                    TextButton(onClick = { mode = "products" }, enabled = !loading) {
                        Text(copy.products, color = if (mode == "products") SageGreen else MutedGreen, fontWeight = if (mode == "products") FontWeight.Bold else FontWeight.Normal)
                    }
                }
                Button(
                    onClick = {
                        error = null
                        // ACTION_IMAGE_CAPTURE lets an external camera app take the shot,
                        // so no CAMERA runtime permission is needed.
                        when {
                            !hasCameraApp(context) -> error = copy.noCamera
                            !launchCamera(context, cameraLauncher) -> error = copy.scanFailed
                            else -> Unit
                        }
                    },
                    enabled = !loading,
                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                    Text(if (loading) copy.analyzing else copy.takePhoto)
                }
                Button(
                    onClick = {
                        error = null
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !loading,
                    colors = ButtonDefaults.buttonColors(containerColor = PaleSage, contentColor = Ink),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                    androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                    Text(copy.choosePhoto)
                }
                if (error != null) Text(error!!, color = Clay, fontSize = 12.sp)
                if (drafts.isNotEmpty()) {
                    Text(copy.scanReview, color = Ink, fontWeight = FontWeight.SemiBold)
                    Column(Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        drafts.forEachIndexed { index, draft ->
                            val product = GroceryCatalog.find(draft.catalogProductId, draft.name)
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                androidx.compose.foundation.layout.Box(
                                    Modifier.size(36.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ProductGlyph(product, draft.name, draft.category, Modifier.size(36.dp))
                                }
                                androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(draft.name, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Text("${draft.quantity} ${draft.unit}", color = MutedGreen, fontSize = 12.sp)
                                }
                                TextButton(onClick = { drafts = drafts.filterIndexed { itemIndex, _ -> itemIndex != index } }, enabled = !loading) {
                                    Text(copy.removeSuggestion, color = MutedGreen)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (drafts.isNotEmpty()) {
                Button(
                    onClick = { onAddItems(drafts.map { it.toFoodItem() }) },
                    enabled = !loading,
                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                    shape = RoundedCornerShape(12.dp),
                ) { Text(copy.addToInventory) }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (loading) cancelAnalysis()
                onDismiss()
            }) {
                Text(if (loading) copy.cancel else copy.close, color = MutedGreen)
            }
        },
        containerColor = Cream,
    )
}

private fun hasCameraApp(context: Context): Boolean =
    Intent(MediaStore.ACTION_IMAGE_CAPTURE).resolveActivity(context.packageManager) != null

private fun launchCamera(context: Context, launcher: androidx.activity.result.ActivityResultLauncher<Uri>): Boolean {
    return try {
        val dir = File(context.cacheDir, "scans").apply { mkdirs() }
        val file = File(dir, "scan.jpg")
        if (file.exists() && !file.delete()) return false
        if (!file.createNewFile()) return false
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        launcher.launch(uri)
        true
    } catch (failure: Exception) {
        false
    }
}
