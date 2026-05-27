package com.fileworld.app

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fileworld.app.ui.theme.FileWorldTheme
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            FileWorldTheme {
                FileWorldApp(incomingFiles = readSharedUris(intent))
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private fun readSharedUris(intent: Intent?): List<Uri> {
        if (intent == null) return emptyList()
        return when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                listOfNotNull(uri)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                } ?: emptyList()
            }
            else -> emptyList()
        }
    }
}

private enum class FileKind(
    val label: String,
    val formats: String,
    val color: Color,
    val icon: ImageVector
) {
    Pdf("PDF", "PDF", Color(0xFFE75F47), Icons.Filled.PictureAsPdf),
    Document("Docs", "DOC, DOCX, TXT, RTF, ODT", Color(0xFF2C6FB7), Icons.Filled.Description),
    Sheet("Sheets", "XLS, XLSX, CSV, TSV", Color(0xFF197A55), Icons.Filled.Tune),
    Presentation("Slides", "PPT, PPTX, KEY, ODP", Color(0xFF9B4C2C), Icons.Filled.AutoFixHigh),
    Image("Images", "JPG, PNG, WEBP, HEIC, SVG, RAW", Color(0xFFB23A84), Icons.Filled.Image),
    Archive("Archives", "ZIP, RAR, 7Z, TAR, APK", Color(0xFF6462B8), Icons.Filled.Archive),
    Media("Media", "Video and audio", Color(0xFF2D7D88), Icons.Filled.InsertDriveFile),
    Other("Files", "Any file", Color(0xFF59635F), Icons.Filled.InsertDriveFile)
}

private data class PickedFile(
    val uri: Uri,
    val name: String,
    val kind: FileKind,
    val mimeType: String,
    val sizeLabel: String,
    val status: String = "Ready"
)

private enum class FileAction {
    Convert,
    Edit,
    Compress,
    Share
}

private enum class ConversionTarget(
    val title: String,
    val subtitle: String,
    val mimeType: String
) {
    ImagePng("Image to PNG", "Decode and write a new PNG file", "image/png"),
    ImageJpg("Image to JPG", "Compress image as a new JPG file", "image/jpeg"),
    ImagesPdf("Image(s) to PDF", "Place image pages in a real PDF", "application/pdf"),
    ImagesDocx("Image(s) to Word", "Create a DOCX with one image per page", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    ImagesPptx("Image(s) to PowerPoint", "Create a PPTX with one image per slide", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
    PdfDocx("PDF to Word", "OCR pages into editable DOCX text", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
}

private data class ToolAction(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun FileWorldApp(incomingFiles: List<Uri>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val files = remember { mutableStateListOf<PickedFile>() }
    var activeTab by remember { mutableStateOf(0) }
    var selectedKind by remember { mutableStateOf<FileKind?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFileKeys by remember { mutableStateOf(setOf<String>()) }
    var notice by remember { mutableStateOf("Local file workspace is ready") }
    var pendingConvertFiles by remember { mutableStateOf<List<PickedFile>>(emptyList()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val newFiles = uris.map { uri -> context.toPickedFile(uri) }
        files.addAll(newFiles)
        notice = if (newFiles.isEmpty()) "No files selected" else "${newFiles.size} file tasks added"
    }

    LaunchedEffect(incomingFiles) {
        val shared = incomingFiles.map { uri -> context.toPickedFile(uri) }
        if (shared.isNotEmpty()) {
            files.addAll(shared)
            notice = "${shared.size} shared file tasks added"
        }
    }

    Scaffold(
        containerColor = Color(0xFFF7F8F2),
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                listOf("Work", "Tools", "Vault").forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = activeTab == index,
                        onClick = { activeTab = index },
                        icon = {
                            val icon = when (index) {
                                0 -> Icons.Filled.InsertDriveFile
                                1 -> Icons.Filled.AutoFixHigh
                                else -> Icons.Filled.Lock
                            }
                            Icon(icon, contentDescription = label)
                        },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
        ) {
            TopBar(
                fileCount = files.size,
                notice = notice,
                onAddFiles = { picker.launch(arrayOf("*/*")) }
            )

            when (activeTab) {
                0 -> WorkQueue(
                    files = files,
                    selectedKind = selectedKind,
                    searchQuery = searchQuery,
                    selectedFileKeys = selectedFileKeys,
                    onKindSelected = { selectedKind = it },
                    onSearchChange = { searchQuery = it },
                    onSelectionChange = { file, selected ->
                        selectedFileKeys = if (selected) {
                            selectedFileKeys + file.selectionKey
                        } else {
                            selectedFileKeys - file.selectionKey
                        }
                    },
                    onSelectVisible = { visible ->
                        selectedFileKeys = selectedFileKeys + visible.map { it.selectionKey }
                    },
                    onClearSelection = { selectedFileKeys = emptySet() },
                    onRemove = { file ->
                        files.remove(file)
                        selectedFileKeys = selectedFileKeys - file.selectionKey
                    },
                    onClearAll = {
                        files.clear()
                        selectedKind = null
                        searchQuery = ""
                        selectedFileKeys = emptySet()
                        notice = "Workspace cleared"
                    },
                    onAddFiles = { picker.launch(arrayOf("*/*")) },
                    onAction = { file, action ->
                        if (action == FileAction.Convert) {
                            pendingConvertFiles = listOf(file)
                            return@WorkQueue
                        }
                        scope.launch {
                            val result = runCatching { runFileAction(context, file, action) }
                                .getOrElse { ActionResult(it.message ?: "File action failed") }
                            notice = result.message
                            Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                            result.createdFiles.forEach { output -> files.add(context.toPickedFile(output)) }
                            if (result.shouldShare && result.shareUri != null) {
                                context.shareFile(result.shareUri, result.mimeType)
                            }
                        }
                    },
                    onBatchAction = { selectedFiles, action ->
                        if (action == FileAction.Convert) {
                            pendingConvertFiles = selectedFiles
                            return@WorkQueue
                        }
                        scope.launch {
                            val result = runCatching { runBatchFileAction(context, selectedFiles, action) }
                                .getOrElse { ActionResult(it.message ?: "Batch action failed") }
                            notice = result.message
                            Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                            result.createdFiles.forEach { output -> files.add(context.toPickedFile(output)) }
                            if (result.shouldShare && result.shareUri != null) {
                                context.shareFile(result.shareUri, result.mimeType)
                            }
                            selectedFileKeys = emptySet()
                        }
                    }
                )
                1 -> ToolsHub(
                    files = files,
                    onCreateZip = {
                        scope.launch {
                            val result = runCatching { createZipBundle(context, files) }
                                .getOrElse { ActionResult(it.message ?: "Could not create ZIP") }
                            notice = result.message
                            Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                            result.createdFiles.forEach { output -> files.add(context.toPickedFile(output)) }
                        }
                    },
                    onBatchConvert = { target ->
                        scope.launch {
                            val result = runCatching { runBatchConversion(context, files, target) }
                                .getOrElse { ActionResult(it.message ?: "Could not convert files") }
                            notice = result.message
                            Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                            result.createdFiles.forEach { output -> files.add(context.toPickedFile(output)) }
                        }
                    }
                )
                2 -> VaultHub(files = files)
            }
        }
    }

    if (pendingConvertFiles.isNotEmpty()) {
        ConversionDialog(
            files = pendingConvertFiles,
            onDismiss = { pendingConvertFiles = emptyList() },
            onConvert = { target ->
                val convertingFiles = pendingConvertFiles
                pendingConvertFiles = emptyList()
                scope.launch {
                    val result = runCatching { runConversion(context, convertingFiles, target) }
                        .getOrElse { ActionResult(it.message ?: "Could not convert selected files") }
                    notice = result.message
                    Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                    result.createdFiles.forEach { output -> files.add(context.toPickedFile(output)) }
                    selectedFileKeys = emptySet()
                }
            }
        )
    }
}

@Composable
private fun TopBar(fileCount: Int, notice: String, onAddFiles: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF7F8F2))
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("FileWorld", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color(0xFF17211F))
                Text("All file tasks in one mobile workspace", color = Color(0xFF59635F), fontSize = 13.sp)
            }
            IconButton(
                onClick = onAddFiles,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF1B7F79))
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add files", tint = Color.White)
            }
        }
        Spacer(Modifier.height(14.dp))
        ElevatedCard(shape = RoundedCornerShape(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFE9F3EF)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(fileCount.toString(), fontWeight = FontWeight.Black, color = Color(0xFF1B7F79))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Active workspace", fontWeight = FontWeight.Bold, color = Color(0xFF17211F))
                    Text(notice, color = Color(0xFF59635F), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun WorkQueue(
    files: List<PickedFile>,
    selectedKind: FileKind?,
    searchQuery: String,
    selectedFileKeys: Set<String>,
    onKindSelected: (FileKind?) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectionChange: (PickedFile, Boolean) -> Unit,
    onSelectVisible: (List<PickedFile>) -> Unit,
    onClearSelection: () -> Unit,
    onRemove: (PickedFile) -> Unit,
    onClearAll: () -> Unit,
    onAddFiles: () -> Unit,
    onAction: (PickedFile, FileAction) -> Unit,
    onBatchAction: (List<PickedFile>, FileAction) -> Unit
) {
    val normalizedSearch = searchQuery.trim()
    val visibleFiles = files
        .asSequence()
        .filter { selectedKind == null || it.kind == selectedKind }
        .filter { file ->
            normalizedSearch.isEmpty() ||
                file.name.contains(normalizedSearch, ignoreCase = true) ||
                file.kind.label.contains(normalizedSearch, ignoreCase = true) ||
                file.mimeType.contains(normalizedSearch, ignoreCase = true)
        }
        .toList()
    val selectedFiles = files.filter { it.selectionKey in selectedFileKeys }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Workspace", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color(0xFF17211F))
                    Text("${visibleFiles.size} of ${files.size} files visible", color = Color(0xFF59635F), fontSize = 13.sp)
                }
                if (files.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onSelectVisible(visibleFiles) }) {
                            Text("Select shown")
                        }
                        TextButton(onClick = onClearAll) {
                            Text("Clear")
                        }
                    }
                }
            }
        }

        if (selectedFiles.isNotEmpty()) {
            item {
                SelectionBar(
                    selectedCount = selectedFiles.size,
                    onConvert = { onBatchAction(selectedFiles, FileAction.Convert) },
                    onCompress = { onBatchAction(selectedFiles, FileAction.Compress) },
                    onShare = { onBatchAction(selectedFiles, FileAction.Share) },
                    onClear = onClearSelection
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Search name, type, or MIME") },
                shape = RoundedCornerShape(8.dp)
            )
        }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedKind == null,
                    onClick = { onKindSelected(null) },
                    label = { Text("All ${files.size}") }
                )
                FileKind.entries.forEach { kind ->
                    val count = files.count { it.kind == kind }
                    FilterChip(
                        selected = selectedKind == kind,
                        onClick = { onKindSelected(kind) },
                        label = { Text("${kind.label} $count") },
                        leadingIcon = { Icon(kind.icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
        }

        if (files.isEmpty()) {
            item {
                EmptyState(onAddFiles = onAddFiles)
            }
        } else if (visibleFiles.isEmpty()) {
            item {
                EmptyFilteredState()
            }
        } else {
            itemsIndexed(visibleFiles, key = { index, file -> "${file.uri}#$index" }) { _, file ->
                FileCard(
                    file = file,
                    selected = file.selectionKey in selectedFileKeys,
                    onSelectedChange = { onSelectionChange(file, it) },
                    onRemove = { onRemove(file) },
                    onAction = { onAction(file, it) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectionBar(
    selectedCount: Int,
    onConvert: () -> Unit,
    onCompress: () -> Unit,
    onShare: () -> Unit,
    onClear: () -> Unit
) {
    ElevatedCard(shape = RoundedCornerShape(8.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("$selectedCount selected", fontWeight = FontWeight.Bold, color = Color(0xFF17211F))
                TextButton(onClick = onClear) {
                    Text("Done")
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniAction("Convert", Icons.Filled.SwapHoriz, onClick = onConvert)
                MiniAction("ZIP", Icons.Filled.Compress, onClick = onCompress)
                MiniAction("Share ZIP", Icons.Filled.Share, onClick = onShare)
            }
        }
    }
}

@Composable
private fun EmptyFilteredState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = Color(0xFF59635F), modifier = Modifier.size(42.dp))
        Spacer(Modifier.height(12.dp))
        Text("No files match this view", fontWeight = FontWeight.Bold, color = Color(0xFF17211F))
        Text("Try another search or file type.", color = Color(0xFF59635F), fontSize = 13.sp)
    }
}

@Composable
private fun EmptyState(onAddFiles: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFE7ECE7)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.InsertDriveFile, contentDescription = null, tint = Color(0xFF1B7F79), modifier = Modifier.size(42.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("Add any file to begin", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF17211F))
        Text("Docs, PDFs, photos, slides, ZIPs, audio, video, and more.", color = Color(0xFF59635F))
        Spacer(Modifier.height(16.dp))
        Button(onClick = onAddFiles, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B7F79))) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Choose files")
        }
    }
}

@Composable
private fun ConversionDialog(
    files: List<PickedFile>,
    onDismiss: () -> Unit,
    onConvert: (ConversionTarget) -> Unit
) {
    val options = files.conversionTargets()
    val title = if (files.size == 1) "Convert ${files.first().name}" else "Convert ${files.size} files"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (options.isEmpty()) {
                    Text("No real offline conversion is available for this file type yet.", color = Color(0xFF59635F))
                } else {
                    options.forEach { target ->
                        OutlinedButton(
                            onClick = { onConvert(target) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(target.title, fontWeight = FontWeight.Bold)
                                Text(target.subtitle, fontSize = 12.sp, color = Color(0xFF59635F))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FileCard(
    file: PickedFile,
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    onRemove: () -> Unit,
    onAction: (FileAction) -> Unit
) {
    ElevatedCard(shape = RoundedCornerShape(8.dp), modifier = Modifier.clickable { onSelectedChange(!selected) }) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = selected,
                    onCheckedChange = onSelectedChange
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(file.kind.color.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(file.kind.icon, contentDescription = file.kind.label, tint = file.kind.color)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(file.name, fontWeight = FontWeight.Bold, color = Color(0xFF17211F), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${file.kind.label} - ${file.sizeLabel} - ${file.mimeType}", color = Color(0xFF59635F), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Filled.Delete, contentDescription = "Remove ${file.name}", tint = Color(0xFF8E4A40))
                }
            }
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniAction("Convert/export", Icons.Filled.SwapHoriz, onClick = { onAction(FileAction.Convert) })
                MiniAction("Edit copy", Icons.Filled.Edit, onClick = { onAction(FileAction.Edit) })
                MiniAction("Compress", Icons.Filled.Compress, onClick = { onAction(FileAction.Compress) })
                MiniAction("Share", Icons.Filled.Share, onClick = { onAction(FileAction.Share) })
            }
        }
    }
}

@Composable
private fun MiniAction(label: String, icon: ImageVector, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 12.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToolsHub(
    files: List<PickedFile>,
    onCreateZip: () -> Unit,
    onBatchConvert: (ConversionTarget) -> Unit
) {
    val actions = listOf(
        ToolAction("Real conversions", "Images to PDF, Word, PowerPoint; PDF pages to Word", Icons.Filled.SwapHoriz, Color(0xFF1B7F79)),
        ToolAction("Editable copies", "Create safe working copies for any format", Icons.Filled.Edit, Color(0xFF2C6FB7)),
        ToolAction("Image studio", "Images convert to PNG or compressed JPG", Icons.Filled.Image, Color(0xFFB23A84)),
        ToolAction("Archive manager", "Bundle any mix of files into ZIP", Icons.Filled.Archive, Color(0xFF6462B8)),
        ToolAction("Find and organize", "Search by name, type, MIME, and category", Icons.Filled.Search, Color(0xFF9B4C2C)),
        ToolAction("Batch ready", "Add many files and run actions one by one", Icons.Filled.AutoFixHigh, Color(0xFFE75F47))
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Toolbox", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color(0xFF17211F))
            Text("${files.size} files available for batch work", color = Color(0xFF59635F), fontSize = 13.sp)
        }
        item {
            Button(
                onClick = onCreateZip,
                enabled = files.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B7F79)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Filled.Archive, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Create ZIP from selected files")
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniAction("Images to PDF", Icons.Filled.PictureAsPdf, onClick = { onBatchConvert(ConversionTarget.ImagesPdf) })
                MiniAction("Images to Word", Icons.Filled.Description, onClick = { onBatchConvert(ConversionTarget.ImagesDocx) })
                MiniAction("Images to PPT", Icons.Filled.AutoFixHigh, onClick = { onBatchConvert(ConversionTarget.ImagesPptx) })
            }
        }
        items(actions) { action ->
            ToolCard(action)
        }
    }
}

@Composable
private fun ToolCard(action: ToolAction) {
    ElevatedCard(shape = RoundedCornerShape(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(action.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(action.icon, contentDescription = null, tint = action.accent)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(action.title, fontWeight = FontWeight.Bold, color = Color(0xFF17211F))
                Text(action.subtitle, color = Color(0xFF59635F), fontSize = 13.sp)
            }
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFFCAD4CE))
        }
    }
}

@Composable
private fun VaultHub(files: List<PickedFile>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Vault", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color(0xFF17211F))
            Text("Privacy, cleanup, and release-ready file handling", color = Color(0xFF59635F), fontSize = 13.sp)
        }
        item {
            ElevatedCard(shape = RoundedCornerShape(8.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Security checklist", fontWeight = FontWeight.Bold, color = Color(0xFF17211F))
                    Spacer(Modifier.height(12.dp))
                    SecurityRow("Encrypt output files", files.isNotEmpty())
                    SecurityRow("Remove metadata before sharing", true)
                    SecurityRow("Use Android file picker permissions", true)
                    SecurityRow("Prepare Play Store privacy notes", true)
                }
            }
        }
        item {
            ElevatedCard(shape = RoundedCornerShape(8.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Next production engines", fontWeight = FontWeight.Bold, color = Color(0xFF17211F))
                    Spacer(Modifier.height(10.dp))
                    Text("Connect native libraries for PDF editing, image processing, office conversion, ZIP extraction, and optional cloud conversion for formats Android cannot safely process offline.", color = Color(0xFF59635F), fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun SecurityRow(label: String, done: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = if (done) Color(0xFF197A55) else Color(0xFFCAD4CE))
        Spacer(Modifier.width(10.dp))
        Text(label, color = Color(0xFF24312F), fontSize = 14.sp)
    }
}

private fun android.content.Context.toPickedFile(uri: Uri): PickedFile {
    var size: Long? = null
    val name = contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (cursor.moveToFirst() && sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
            size = cursor.getLong(sizeIndex)
        }
        if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
    } ?: uri.lastPathSegment ?: "Selected file"
    val mimeType = contentResolver.getType(uri) ?: name.detectMimeType()

    return PickedFile(
        uri = uri,
        name = name,
        kind = name.detectKind(mimeType),
        mimeType = mimeType,
        sizeLabel = size.toFileSizeLabel()
    )
}

private fun android.content.Context.toPickedFile(file: File): PickedFile {
    val mimeType = file.name.detectMimeType()
    return PickedFile(
        uri = file.toShareUri(this),
        name = file.name,
        kind = file.name.detectKind(mimeType),
        mimeType = mimeType,
        sizeLabel = file.length().toFileSizeLabel()
    )
}

private fun PickedFile.conversionTargets(): List<ConversionTarget> = when (kind) {
    FileKind.Image -> listOf(
        ConversionTarget.ImagePng,
        ConversionTarget.ImageJpg,
        ConversionTarget.ImagesPdf,
        ConversionTarget.ImagesDocx,
        ConversionTarget.ImagesPptx
    )
    FileKind.Pdf -> listOf(ConversionTarget.PdfDocx)
    else -> emptyList()
}

private fun List<PickedFile>.conversionTargets(): List<ConversionTarget> {
    if (isEmpty()) return emptyList()
    if (size == 1) return first().conversionTargets()
    val allImages = all { it.kind == FileKind.Image }
    return if (allImages) {
        listOf(
            ConversionTarget.ImagesPdf,
            ConversionTarget.ImagesDocx,
            ConversionTarget.ImagesPptx
        )
    } else {
        emptyList()
    }
}

private val PickedFile.selectionKey: String
    get() = uri.toString()

private fun String.detectKind(mimeType: String = detectMimeType()): FileKind {
    val ext = substringAfterLast('.', "").lowercase()
    if (mimeType.startsWith("image/")) return FileKind.Image
    if (mimeType.startsWith("video/") || mimeType.startsWith("audio/")) return FileKind.Media
    if (mimeType == "application/pdf") return FileKind.Pdf
    return when (ext) {
        "pdf" -> FileKind.Pdf
        "doc", "docx", "txt", "rtf", "odt", "md", "html", "htm", "json", "xml", "log", "ini", "yaml", "yml" -> FileKind.Document
        "xls", "xlsx", "csv", "tsv", "ods", "numbers" -> FileKind.Sheet
        "ppt", "pptx", "odp", "key" -> FileKind.Presentation
        "jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "svg", "bmp", "tif", "tiff", "avif", "raw", "dng" -> FileKind.Image
        "zip", "rar", "7z", "tar", "gz", "tgz", "bz2", "xz", "apk", "aab", "jar" -> FileKind.Archive
        "mp4", "mov", "mkv", "webm", "avi", "m4v", "mp3", "wav", "aac", "flac", "ogg", "m4a", "opus" -> FileKind.Media
        else -> FileKind.Other
    }
}

private fun String.detectMimeType(): String {
    val ext = substringAfterLast('.', "").lowercase()
    return when (ext) {
        "pdf" -> "application/pdf"
        "txt", "md", "log", "csv", "tsv" -> "text/plain"
        "html", "htm" -> "text/html"
        "json" -> "application/json"
        "xml" -> "application/xml"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "svg" -> "image/svg+xml"
        "mp4", "m4v" -> "video/mp4"
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "zip" -> "application/zip"
        else -> "*/*"
    }
}

private fun Long?.toFileSizeLabel(): String {
    val bytes = this ?: return "Unknown size"
    if (bytes < 1024) return "$bytes B"
    val units = listOf("KB", "MB", "GB")
    var value = bytes / 1024.0
    var unitIndex = 0
    while (value >= 1024 && unitIndex < units.lastIndex) {
        value /= 1024.0
        unitIndex += 1
    }
    return String.format(Locale.US, "%.1f %s", value, units[unitIndex])
}

private data class ActionResult(
    val message: String,
    val shareUri: Uri? = null,
    val mimeType: String = "*/*",
    val outputFile: File? = null,
    val outputFiles: List<File> = emptyList(),
    val shouldShare: Boolean = false
) {
    val createdFiles: List<File>
        get() = outputFiles + listOfNotNull(outputFile)
}

private suspend fun runFileAction(
    context: android.content.Context,
    file: PickedFile,
    action: FileAction
): ActionResult = withContext(Dispatchers.IO) {
    when (action) {
        FileAction.Convert -> ActionResult("Choose a conversion format")
        FileAction.Compress -> {
            if (file.kind == FileKind.Image) {
                val output = context.convertImage(file, Bitmap.CompressFormat.JPEG, "jpg", 72)
                ActionResult("Created compressed JPG: ${output.name}", output.toShareUri(context), "image/jpeg", output)
            } else {
                val output = context.createZipFile(listOf(file), "${file.name.substringBeforeLast('.').safeFileName()}_${timestamp()}.zip")
                ActionResult("Created ZIP: ${output.name}", output.toShareUri(context), "application/zip", output)
            }
        }
        FileAction.Edit -> {
            val output = context.copyToOutput(file, "edit")
            ActionResult("Created working copy: ${output.name}", output.toShareUri(context), file.mimeType, output)
        }
        FileAction.Share -> {
            val output = context.copyToOutput(file, "share")
            ActionResult("Ready to share ${file.name}", output.toShareUri(context), file.mimeType, output, shouldShare = true)
        }
    }
}

private suspend fun runBatchFileAction(
    context: android.content.Context,
    files: List<PickedFile>,
    action: FileAction
): ActionResult = withContext(Dispatchers.IO) {
    if (files.isEmpty()) return@withContext ActionResult("Select files first")
    when (action) {
        FileAction.Convert -> ActionResult("Choose a conversion format")
        FileAction.Compress -> {
            val output = context.createZipFile(files, "fileworld_selected_${timestamp()}.zip")
            ActionResult("Created ZIP from ${files.size} selected files: ${output.name}", output.toShareUri(context), "application/zip", output)
        }
        FileAction.Edit -> {
            val outputs = files.map { context.copyToOutput(it, "edit") }
            ActionResult("Created ${outputs.size} working copies", outputFiles = outputs)
        }
        FileAction.Share -> {
            val output = context.createZipFile(files, "fileworld_share_${timestamp()}.zip")
            ActionResult("Ready to share ${files.size} selected files", output.toShareUri(context), "application/zip", output, shouldShare = true)
        }
    }
}

private suspend fun runConversion(
    context: android.content.Context,
    files: List<PickedFile>,
    target: ConversionTarget
): ActionResult = withContext(Dispatchers.IO) {
    val output = when (target) {
        ConversionTarget.ImagePng -> context.convertImage(files.first(), Bitmap.CompressFormat.PNG, "png", 96)
        ConversionTarget.ImageJpg -> context.convertImage(files.first(), Bitmap.CompressFormat.JPEG, "jpg", 82)
        ConversionTarget.ImagesPdf -> context.createPdfFromImages(files.onlyImages())
        ConversionTarget.ImagesDocx -> context.createDocxFromImages(files.onlyImages())
        ConversionTarget.ImagesPptx -> context.createPptxFromImages(files.onlyImages())
        ConversionTarget.PdfDocx -> context.createDocxFromPdf(files.first())
    }
    ActionResult("Created ${target.title}: ${output.name}", output.toShareUri(context), target.mimeType, output)
}

private suspend fun runBatchConversion(
    context: android.content.Context,
    files: List<PickedFile>,
    target: ConversionTarget
): ActionResult = withContext(Dispatchers.IO) {
    runConversion(context, files.onlyImages(), target)
}

private suspend fun createZipBundle(
    context: android.content.Context,
    files: List<PickedFile>
): ActionResult = withContext(Dispatchers.IO) {
    if (files.isEmpty()) return@withContext ActionResult("Choose files before creating a ZIP")

    val output = context.createZipFile(files, "fileworld_bundle_${timestamp()}.zip")

    ActionResult("Created ZIP with ${files.size} files: ${output.name}", output.toShareUri(context), "application/zip", output)
}

private fun android.content.Context.createZipFile(files: List<PickedFile>, fileName: String): File {
    val output = outputFile(fileName)
    ZipOutputStream(FileOutputStream(output)).use { zip ->
        files.forEachIndexed { index, picked ->
            val safeName = picked.name.safeFileName().ifBlank { "file_$index" }
            zip.putNextEntry(ZipEntry(safeName))
            contentResolver.openInputStream(picked.uri)?.use { input ->
                input.copyTo(zip)
            }
            zip.closeEntry()
        }
    }
    return output
}

private fun android.content.Context.convertImage(
    file: PickedFile,
    format: Bitmap.CompressFormat,
    extension: String,
    quality: Int
): File {
    val bitmap = contentResolver.openInputStream(file.uri)?.use { input ->
        BitmapFactory.decodeStream(input)
    } ?: error("This image could not be decoded")

    val baseName = file.name.substringBeforeLast('.').safeFileName().ifBlank { "image" }
    val output = outputFile("${baseName}_${timestamp()}.$extension")
    FileOutputStream(output).use { stream ->
        bitmap.compress(format, quality, stream)
    }
    bitmap.recycle()
    return output
}

private fun List<PickedFile>.onlyImages(): List<PickedFile> {
    val images = filter { it.kind == FileKind.Image }
    if (images.isEmpty()) error("Choose at least one image file for this conversion")
    return images
}

private fun android.content.Context.createPdfFromImages(files: List<PickedFile>): File {
    val images = files.onlyImages()
    val output = outputFile("images_${timestamp()}.pdf")
    val document = PdfDocument()
    try {
        images.forEachIndexed { index, file ->
            val bitmap = decodeBitmap(file)
            val pageWidth = 595
            val pageHeight = 842
            val page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create())
            page.canvas.drawColor(android.graphics.Color.WHITE)
            drawBitmapFitCenter(page.canvas, bitmap, pageWidth, pageHeight)
            document.finishPage(page)
            bitmap.recycle()
        }
        FileOutputStream(output).use { document.writeTo(it) }
    } finally {
        document.close()
    }
    return output
}

private fun android.content.Context.createDocxFromImages(files: List<PickedFile>): File {
    val images = files.onlyImages()
    val output = outputFile("images_${timestamp()}.docx")
    ZipOutputStream(FileOutputStream(output)).use { zip ->
        zip.textEntry("[Content_Types].xml", docxContentTypes())
        zip.textEntry("_rels/.rels", relsXml("officeDocument", "word/document.xml"))
        zip.textEntry("word/_rels/document.xml.rels", docxRels(images.size))
        zip.textEntry("word/document.xml", docxDocumentXml(images))
        images.forEachIndexed { index, file ->
            zip.bytesEntry("word/media/image${index + 1}.png", imagePngBytes(file))
        }
    }
    return output
}

private fun android.content.Context.createPptxFromImages(files: List<PickedFile>): File {
    val images = files.onlyImages()
    val output = outputFile("images_${timestamp()}.pptx")
    ZipOutputStream(FileOutputStream(output)).use { zip ->
        zip.textEntry("[Content_Types].xml", pptxContentTypes(images.size))
        zip.textEntry("_rels/.rels", relsXml("officeDocument", "ppt/presentation.xml"))
        zip.textEntry("ppt/presentation.xml", pptxPresentationXml(images.size))
        zip.textEntry("ppt/_rels/presentation.xml.rels", pptxPresentationRels(images.size))
        images.forEachIndexed { index, file ->
            val slideNumber = index + 1
            zip.textEntry("ppt/slides/slide$slideNumber.xml", pptxSlideXml(slideNumber))
            zip.textEntry("ppt/slides/_rels/slide$slideNumber.xml.rels", pptxSlideRels(slideNumber))
            zip.bytesEntry("ppt/media/image$slideNumber.png", imagePngBytes(file))
        }
    }
    return output
}

private fun android.content.Context.createDocxFromTextPages(sourceName: String, pages: List<String>): File {
    val output = outputFile("${sourceName.substringBeforeLast('.').safeFileName()}_ocr_${timestamp()}.docx")
    ZipOutputStream(FileOutputStream(output)).use { zip ->
        zip.textEntry("[Content_Types].xml", docxContentTypes())
        zip.textEntry("_rels/.rels", relsXml("officeDocument", "word/document.xml"))
        zip.textEntry("word/document.xml", docxTextDocumentXml(sourceName, pages))
    }
    return output
}

private suspend fun android.content.Context.createDocxFromPdf(file: PickedFile): File {
    if (file.kind != FileKind.Pdf) error("Choose a PDF file for PDF to Word")
    val pages = ocrPdfPages(file)
    return createDocxFromTextPages(file.name, pages)
}

private suspend fun android.content.Context.ocrPdfPages(file: PickedFile): List<String> {
    val inputCopy = copyToOutput(file, "render_source")
    val pages = mutableListOf<String>()
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    ParcelFileDescriptor.open(inputCopy, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
        PdfRenderer(descriptor).use { renderer ->
            for (index in 0 until renderer.pageCount) {
                renderer.openPage(index).use { page ->
                    val scale = 2
                    val bitmap = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(android.graphics.Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    val result = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
                    pages += result.toReadableText().ifBlank { "[No text recognized on page ${index + 1}]" }
                    bitmap.recycle()
                }
            }
        }
    }
    recognizer.close()
    inputCopy.delete()
    if (pages.isEmpty()) error("This PDF has no renderable pages")
    return pages
}

private suspend fun <T> Task<T>.await(): T =
    suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result -> continuation.resume(result) }
        addOnFailureListener { error -> continuation.resumeWithException(error) }
        addOnCanceledListener { continuation.cancel() }
    }

private fun Text.toReadableText(): String =
    textBlocks.joinToString("\n\n") { block ->
        block.lines.joinToString("\n") { line -> line.text }
    }.ifBlank { text }

private fun android.content.Context.decodeBitmap(file: PickedFile): Bitmap =
    contentResolver.openInputStream(file.uri)?.use { input ->
        BitmapFactory.decodeStream(input)
    } ?: error("${file.name} could not be decoded as an image")

private fun android.content.Context.imagePngBytes(file: PickedFile): ByteArray {
    val bitmap = decodeBitmap(file)
    val bytes = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, bytes)
    bitmap.recycle()
    return bytes.toByteArray()
}

private fun drawBitmapFitCenter(canvas: Canvas, bitmap: Bitmap, pageWidth: Int, pageHeight: Int) {
    val padding = 36f
    val maxWidth = pageWidth - padding * 2
    val maxHeight = pageHeight - padding * 2
    val scale = minOf(maxWidth / bitmap.width, maxHeight / bitmap.height)
    val width = bitmap.width * scale
    val height = bitmap.height * scale
    val left = (pageWidth - width) / 2f
    val top = (pageHeight - height) / 2f
    val destination = android.graphics.RectF(left, top, left + width, top + height)
    canvas.drawBitmap(bitmap, null, destination, null)
}

private fun ZipOutputStream.textEntry(name: String, value: String) {
    bytesEntry(name, value.toByteArray(Charsets.UTF_8))
}

private fun ZipOutputStream.bytesEntry(name: String, value: ByteArray) {
    putNextEntry(ZipEntry(name))
    write(value)
    closeEntry()
}

private fun relsXml(type: String, target: String): String =
    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/$type" Target="$target"/>
</Relationships>"""

private fun docxContentTypes(): String =
    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Default Extension="png" ContentType="image/png"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

private fun docxRels(imageCount: Int): String =
    buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        repeat(imageCount) { index ->
            append("""<Relationship Id="rId${index + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/image${index + 1}.png"/>""")
        }
        append("</Relationships>")
    }

private fun docxDocumentXml(images: List<PickedFile>): String =
    buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">
<w:body>""")
        images.forEachIndexed { index, file ->
            val id = index + 1
            append("""<w:p><w:r><w:drawing><wp:inline distT="0" distB="0" distL="0" distR="0"><wp:extent cx="5486400" cy="7315200"/><wp:docPr id="$id" name="${file.name.xmlEscape()}"/><a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture"><pic:pic><pic:nvPicPr><pic:cNvPr id="$id" name="${file.name.xmlEscape()}"/><pic:cNvPicPr/></pic:nvPicPr><pic:blipFill><a:blip r:embed="rId$id"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill><pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="5486400" cy="7315200"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>""")
            if (id < images.size) append("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
        }
        append("""<w:sectPr><w:pgSz w:w="12240" w:h="15840"/><w:pgMar w:top="720" w:right="720" w:bottom="720" w:left="720"/></w:sectPr></w:body></w:document>""")
    }

private fun docxTextDocumentXml(sourceName: String, pages: List<String>): String =
    buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>""")
        append(wordParagraph("OCR text from ${sourceName.substringBeforeLast('.')}"))
        pages.forEachIndexed { pageIndex, pageText ->
            append(wordParagraph("Page ${pageIndex + 1}", bold = true))
            pageText.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEach { line -> append(wordParagraph(line)) }
            if (pageIndex < pages.lastIndex) {
                append("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
            }
        }
        append("""<w:sectPr><w:pgSz w:w="12240" w:h="15840"/><w:pgMar w:top="720" w:right="720" w:bottom="720" w:left="720"/></w:sectPr></w:body></w:document>""")
    }

private fun wordParagraph(text: String, bold: Boolean = false): String {
    val runProperties = if (bold) "<w:rPr><w:b/></w:rPr>" else ""
    return """<w:p><w:r>$runProperties<w:t xml:space="preserve">${text.xmlEscape()}</w:t></w:r></w:p>"""
}

private fun pptxContentTypes(slideCount: Int): String =
    buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Default Extension="png" ContentType="image/png"/>
  <Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>""")
        repeat(slideCount) { index ->
            append("""<Override PartName="/ppt/slides/slide${index + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>""")
        }
        append("</Types>")
    }

private fun pptxPresentationXml(slideCount: Int): String =
    buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:presentation xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><p:sldIdLst>""")
        repeat(slideCount) { index ->
            append("""<p:sldId id="${256 + index}" r:id="rId${index + 1}"/>""")
        }
        append("""</p:sldIdLst><p:sldSz cx="9144000" cy="6858000" type="screen4x3"/><p:notesSz cx="6858000" cy="9144000"/></p:presentation>""")
    }

private fun pptxPresentationRels(slideCount: Int): String =
    buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        repeat(slideCount) { index ->
            append("""<Relationship Id="rId${index + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide${index + 1}.xml"/>""")
        }
        append("</Relationships>")
    }

private fun pptxSlideXml(slideNumber: Int): String =
    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><p:cSld><p:spTree><p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr><p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr><p:pic><p:nvPicPr><p:cNvPr id="2" name="Image $slideNumber"/><p:cNvPicPr/><p:nvPr/></p:nvPicPr><p:blipFill><a:blip r:embed="rId1"/><a:stretch><a:fillRect/></a:stretch></p:blipFill><p:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="9144000" cy="6858000"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr></p:pic></p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:sld>"""

private fun pptxSlideRels(slideNumber: Int): String =
    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="../media/image$slideNumber.png"/></Relationships>"""

private fun String.xmlEscape(): String =
    replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

private fun android.content.Context.copyToOutput(file: PickedFile, suffix: String): File {
    val extension = file.name.substringAfterLast('.', "bin").ifBlank { "bin" }
    val baseName = file.name.substringBeforeLast('.').safeFileName().ifBlank { "file" }
    val output = outputFile("${baseName}_${suffix}_${timestamp()}.$extension")
    contentResolver.openInputStream(file.uri)?.use { input ->
        FileOutputStream(output).use { outputStream ->
            input.copyTo(outputStream)
        }
    } ?: error("This file could not be opened")
    return output
}

private fun android.content.Context.outputFile(name: String): File {
    val directory = File(getExternalFilesDir(null), "FileWorld")
    directory.mkdirs()
    return File(directory, name.safeFileName())
}

private fun File.toShareUri(context: android.content.Context): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.provider", this)

private fun android.content.Context.shareFile(uri: Uri, mimeType: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    startActivity(Intent.createChooser(intent, "Share FileWorld output"))
}

private fun String.safeFileName(): String =
    replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_')

private fun timestamp(): String =
    SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
