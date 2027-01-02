package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.SavedScanDocument
import com.example.domain.ScanPageItem
import com.example.domain.ScannerImageProcessor
import com.example.ui.components.CompactSearchField
import com.example.ui.components.ExpressiveLoadingIndicator
import com.example.ui.components.ScanPageEditorDialog
import com.example.ui.components.appCardBorder
import com.example.ui.components.appCardTonalElevation
import com.example.ui.i18n.appLanguage
import com.example.ui.i18n.appStrings
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    draftPages: List<ScanPageItem>,
    draftTitle: String,
    onDraftPagesChange: (List<ScanPageItem>) -> Unit,
    onDraftTitleChange: (String) -> Unit,
    onOpenPdfInViewer: (Uri) -> Unit,
    onOpenSettings: () -> Unit = {},
    contentWindowInsets: WindowInsets = WindowInsets.statusBars,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val s = appStrings()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var fabExpanded by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var savedDocs by remember { mutableStateOf<List<SavedScanDocument>>(emptyList()) }
    var editingPage by remember { mutableStateOf<ScanPageItem?>(null) }
    var showRenameDraftDialog by remember { mutableStateOf(false) }
    var renameTargetDoc by remember { mutableStateOf<SavedScanDocument?>(null) }
    var deleteTargetDoc by remember { mutableStateOf<SavedScanDocument?>(null) }
    var showClearDraftConfirm by remember { mutableStateOf(false) }
    var exportSourceFilePath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    suspend fun refreshSavedDocs() {
        savedDocs = ScannerImageProcessor.loadSavedDocuments(context)
    }

    LaunchedEffect(Unit) {
        refreshSavedDocs()
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingCameraFilePath
        pendingCameraFilePath = null
        val file = path?.let(::File)
        if (success && file != null) {
            scope.launch {
                isBusy = true
                val imported = ScannerImageProcessor.importCameraFileToPageFile(context, file)
                isBusy = false
                if (imported != null) {
                    val newItem = ScanPageItem(file = imported)
                    onDraftPagesChange(draftPages + newItem)
                    if (draftTitle.isBlank()) {
                        onDraftTitleChange(ScannerImageProcessor.defaultDocumentName())
                    }
                    // Open editor right away for polish? User can also tap Edit anytime.
                    snackbarHostState.showSnackbar(s.scannerPhotoAdded(draftPages.size + 1))
                } else {
                    snackbarHostState.showSnackbar(s.scannerCameraReadError)
                }
            }
        } else if (file != null) {
            runCatching { file.delete() }
        }
    }

    fun launchCamera() {
        runCatching {
            val tempFile = ScannerImageProcessor.createTempCameraFile(context)
            val uri = ScannerImageProcessor.getFileProviderUri(context, tempFile)
            pendingCameraFilePath = tempFile.absolutePath
            takePictureLauncher.launch(uri)
        }.onFailure { err ->
            scope.launch {
                snackbarHostState.showSnackbar(err.message ?: s.scannerCameraUnavailable)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(s.scannerCameraPermissionMsg)
            }
        }
    }

    val pickImagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isBusy = true
                val added = mutableListOf<ScanPageItem>()
                uris.forEach { uri ->
                    ScannerImageProcessor.importImageUriToPageFile(context, uri)?.let { file ->
                        added.add(ScanPageItem(file = file))
                    }
                }
                isBusy = false
                if (added.isNotEmpty()) {
                    onDraftPagesChange(draftPages + added)
                    if (draftTitle.isBlank()) {
                        onDraftTitleChange(ScannerImageProcessor.defaultDocumentName())
                    }
                    snackbarHostState.showSnackbar(s.scannerPagesAdded(added.size))
                } else {
                    snackbarHostState.showSnackbar(s.scannerLoadImagesError)
                }
            }
        }
    }

    val createPdfDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { targetUri ->
        val srcPath = exportSourceFilePath
        exportSourceFilePath = null
        val src = srcPath?.let(::File)
        if (targetUri != null && src != null) {
            scope.launch {
                ScannerImageProcessor.copyPdfToUri(context, src, targetUri)
                    .onSuccess { snackbarHostState.showSnackbar(s.scannerSavedToDevice) }
                    .onFailure { err ->
                        snackbarHostState.showSnackbar(err.message ?: s.scannerSaveCopyError)
                    }
            }
        }
    }

    fun requestStandardCameraFallback() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val mlKitScannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        val data = activityResult.data
        when {
            activityResult.resultCode == Activity.RESULT_OK && data != null -> {
                val scanResult = runCatching {
                    GmsDocumentScanningResult.fromActivityResultIntent(data)
                }.getOrNull()
                val scannedPages = scanResult?.pages.orEmpty()
                if (scannedPages.isNotEmpty()) {
                    scope.launch {
                        isBusy = true
                        val added = mutableListOf<ScanPageItem>()
                        scannedPages.forEach { page ->
                            ScannerImageProcessor.importImageUriToPageFile(context, page.imageUri)?.let { file ->
                                added.add(ScanPageItem(file = file))
                            }
                        }
                        isBusy = false
                        if (added.isNotEmpty()) {
                            onDraftPagesChange(draftPages + added)
                            if (draftTitle.isBlank()) {
                                onDraftTitleChange(ScannerImageProcessor.defaultDocumentName())
                            }
                            snackbarHostState.showSnackbar(s.scannerScannedAdded(added.size))
                        } else {
                            val action = snackbarHostState.showSnackbar(
                                message = s.scannerReadScanError,
                                actionLabel = s.scannerStandardCameraBtn,
                                duration = SnackbarDuration.Long
                            )
                            if (action == SnackbarResult.ActionPerformed) {
                                requestStandardCameraFallback()
                            }
                        }
                    }
                } else {
                    scope.launch {
                        val action = snackbarHostState.showSnackbar(
                            message = s.scannerProcessScanError,
                            actionLabel = s.scannerStandardCameraBtn,
                            duration = SnackbarDuration.Long
                        )
                        if (action == SnackbarResult.ActionPerformed) {
                            requestStandardCameraFallback()
                        }
                    }
                }
            }
            activityResult.resultCode == Activity.RESULT_CANCELED -> {
                // User dismissed or cancelled scanner cleanly
            }
            else -> {
                scope.launch {
                    val action = snackbarHostState.showSnackbar(
                        message = s.scannerAutoScanFailed,
                        actionLabel = s.scannerStandardCameraBtn,
                        duration = SnackbarDuration.Long
                    )
                    if (action == SnackbarResult.ActionPerformed) {
                        requestStandardCameraFallback()
                    }
                }
            }
        }
    }

    fun requestCameraFlow() {
        fabExpanded = false
        val activity = context.findActivity()
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            requestStandardCameraFallback()
            return
        }
        runCatching {
            val options = GmsDocumentScannerOptions.Builder()
                .setGalleryImportAllowed(true)
                .setPageLimit(20)
                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                .build()
            val scanner = GmsDocumentScanning.getClient(options)
            scanner.getStartScanIntent(activity)
                .addOnSuccessListener { intentSender ->
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        runCatching {
                            mlKitScannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                        }.onFailure {
                            requestStandardCameraFallback()
                        }
                    }
                }
                .addOnFailureListener {
                    requestStandardCameraFallback()
                }
        }.onFailure {
            requestStandardCameraFallback()
        }
    }

    fun saveDraftAsPdf(clearAfterSave: Boolean = true) {
        if (draftPages.isEmpty()) return
        scope.launch {
            isBusy = true
            val title = draftTitle.ifBlank { ScannerImageProcessor.defaultDocumentName() }
            val result = ScannerImageProcessor.generatePdfFromPages(
                context = context,
                pages = draftPages,
                documentTitle = title,
                saveToLibrary = true
            )
            isBusy = false
            result.onSuccess { saved ->
                if (clearAfterSave) {
                    draftPages.forEach { runCatching { it.file.delete() } }
                    onDraftPagesChange(emptyList())
                    onDraftTitleChange("")
                }
                refreshSavedDocs()
                val action = snackbarHostState.showSnackbar(
                    message = s.scannerSavedMsg(saved.name),
                    actionLabel = s.open,
                    duration = SnackbarDuration.Long
                )
                if (action == SnackbarResult.ActionPerformed) {
                    onOpenPdfInViewer(ScannerImageProcessor.getFileProviderUri(context, saved.file))
                }
            }.onFailure { err ->
                snackbarHostState.showSnackbar(err.message ?: s.scannerSaveError)
            }
        }
    }

    fun shareDraftAsPdf() {
        if (draftPages.isEmpty()) return
        scope.launch {
            isBusy = true
            val title = draftTitle.ifBlank { ScannerImageProcessor.defaultDocumentName() }
            val result = ScannerImageProcessor.generatePdfFromPages(
                context = context,
                pages = draftPages,
                documentTitle = title,
                saveToLibrary = false
            )
            isBusy = false
            result.onSuccess { doc ->
                ScannerImageProcessor.sharePdfFile(context, doc.file)
            }.onFailure { err ->
                snackbarHostState.showSnackbar(err.message ?: s.scannerShareError)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = contentWindowInsets,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = s.scannerTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (draftPages.isNotEmpty()) {
                                    s.scannerSubtitleReady(draftPages.size)
                                } else {
                                    s.scannerSubtitleEmpty
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("scanner_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = s.settingsAndInfo,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (draftPages.isNotEmpty()) {
                    item {
                        DraftDocumentCard(
                            title = draftTitle.ifBlank { ScannerImageProcessor.defaultDocumentName() },
                            pages = draftPages,
                            onRenameClick = { showRenameDraftDialog = true },
                            onEditPage = { editingPage = it },
                            onMoveLeft = { index ->
                                if (index > 0) {
                                    val mutable = draftPages.toMutableList()
                                    val item = mutable.removeAt(index)
                                    mutable.add(index - 1, item)
                                    onDraftPagesChange(mutable)
                                }
                            },
                            onMoveRight = { index ->
                                if (index < draftPages.lastIndex) {
                                    val mutable = draftPages.toMutableList()
                                    val item = mutable.removeAt(index)
                                    mutable.add(index + 1, item)
                                    onDraftPagesChange(mutable)
                                }
                            },
                            onDeletePage = { page ->
                                runCatching { page.file.delete() }
                                onDraftPagesChange(draftPages.filterNot { it.id == page.id })
                            },
                            onSavePdf = { saveDraftAsPdf(clearAfterSave = true) },
                            onSharePdf = { shareDraftAsPdf() },
                            onClearDraft = { showClearDraftConfirm = true }
                        )
                    }
                }

                if (draftPages.isEmpty() && savedDocs.isEmpty()) {
                    item {
                        EmptyScannerCard()
                    }
                }

                if (savedDocs.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.scannerSavedDocsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = s.scannerFileCount(savedDocs.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    item(key = "scanner_search") {
                        CompactSearchField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = s.scannerSearchPlaceholder,
                            clearDescription = s.clearSearchDesc,
                            testTag = "scanner_search_input"
                        )
                    }

                    val trimmedQuery = searchQuery.trim()
                    val filteredDocs = if (trimmedQuery.isEmpty()) {
                        savedDocs
                    } else {
                        savedDocs.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
                    }

                    if (filteredDocs.isEmpty() && trimmedQuery.isNotEmpty()) {
                        item(key = "scanner_search_empty") {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = appCardTonalElevation(),
                                border = appCardBorder(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = s.scannerSearchEmpty(trimmedQuery),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 28.dp)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(filteredDocs, key = { _, doc -> doc.file.absolutePath }) { _, doc ->
                            SavedScanDocCard(
                                doc = doc,
                                onOpen = {
                                    onOpenPdfInViewer(ScannerImageProcessor.getFileProviderUri(context, doc.file))
                                },
                                onShare = { ScannerImageProcessor.sharePdfFile(context, doc.file) },
                                onRename = { renameTargetDoc = doc },
                                onSaveCopy = {
                                    exportSourceFilePath = doc.file.absolutePath
                                    createPdfDocLauncher.launch("${doc.name}.pdf")
                                },
                                onDelete = { deleteTargetDoc = doc }
                            )
                        }
                    }
                }
            }
        }

        // Scrim when expandable FAB is open
        AnimatedVisibility(
            visible = fabExpanded,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable { fabExpanded = false }
            )
        }

        // Floating expandable Scan menu (Kamera / Pilih File)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedVisibility(
                visible = fabExpanded,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExtendedFloatingActionButton(
                        onClick = { requestCameraFlow() },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        icon = { Icon(Icons.Rounded.DocumentScanner, contentDescription = null) },
                        text = { Text(s.scannerAutoScanBtn, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("scanner_option_camera")
                    )
                    ExtendedFloatingActionButton(
                        onClick = {
                            fabExpanded = false
                            requestStandardCameraFallback()
                        },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        icon = { Icon(Icons.Rounded.PhotoCamera, contentDescription = null) },
                        text = { Text(s.scannerStandardCameraBtn, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("scanner_option_standard_camera")
                    )
                    ExtendedFloatingActionButton(
                        onClick = {
                            fabExpanded = false
                            pickImagesLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        icon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null) },
                        text = { Text(s.scannerPickFileBtn, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("scanner_option_file")
                    )
                }
            }

            FloatingActionButton(
                onClick = { fabExpanded = !fabExpanded },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.testTag("scanner_fab")
            ) {
                Icon(
                    imageVector = if (fabExpanded) Icons.Rounded.Close else Icons.Rounded.Add,
                    contentDescription = if (fabExpanded) s.scannerCloseMenuDesc else s.scannerAddDocDesc
                )
            }
        }

        if (isBusy) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = MaterialTheme.shapes.large, tonalElevation = 6.dp) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ExpressiveLoadingIndicator(size = 34.dp, contained = true)
                        Text(s.scannerProcessingDoc, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    // Full-screen Page Editor Dialog
    editingPage?.let { target ->
        val idx = draftPages.indexOfFirst { it.id == target.id }
        if (idx >= 0) {
            ScanPageEditorDialog(
                page = target,
                pageNumber = idx + 1,
                onApply = { updatedEdits ->
                    val updatedList = draftPages.map {
                        if (it.id == target.id) it.copy(edits = updatedEdits) else it
                    }
                    onDraftPagesChange(updatedList)
                    editingPage = null
                },
                onDismiss = { editingPage = null }
            )
        }
    }

    // Rename draft dialog
    if (showRenameDraftDialog) {
        RenameDialog(
            title = s.scannerRenameDraftTitle,
            initialName = draftTitle.ifBlank { ScannerImageProcessor.defaultDocumentName() },
            onConfirm = { newName ->
                onDraftTitleChange(ScannerImageProcessor.sanitizeFileName(newName))
                showRenameDraftDialog = false
            },
            onDismiss = { showRenameDraftDialog = false }
        )
    }

    // Rename saved PDF dialog
    renameTargetDoc?.let { doc ->
        RenameDialog(
            title = s.scannerRenameSavedTitle,
            initialName = doc.name,
            onConfirm = { newName ->
                renameTargetDoc = null
                ScannerImageProcessor.renameSavedDocument(context, doc.file, newName)
                    .onSuccess {
                        scope.launch {
                            refreshSavedDocs()
                            snackbarHostState.showSnackbar(s.scannerRenamedMsg)
                        }
                    }
                    .onFailure { err ->
                        scope.launch {
                            snackbarHostState.showSnackbar(err.message ?: s.scannerRenameError)
                        }
                    }
            },
            onDismiss = { renameTargetDoc = null }
        )
    }

    // Delete saved PDF confirmation
    deleteTargetDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { deleteTargetDoc = null },
            title = { Text(s.scannerDeleteTitle) },
            text = { Text(s.scannerDeleteMsg(doc.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTargetDoc = null
                        ScannerImageProcessor.deleteSavedDocument(doc.file)
                        scope.launch { refreshSavedDocs() }
                    }
                ) {
                    Text(s.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetDoc = null }) { Text(s.cancel) }
            }
        )
    }

    // Clear draft confirmation
    if (showClearDraftConfirm) {
        AlertDialog(
            onDismissRequest = { showClearDraftConfirm = false },
            title = { Text(s.scannerClearDraftTitle) },
            text = { Text(s.scannerClearDraftMsg) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDraftConfirm = false
                        draftPages.forEach { runCatching { it.file.delete() } }
                        onDraftPagesChange(emptyList())
                        onDraftTitleChange("")
                    }
                ) {
                    Text(s.scannerClearDraftConfirm, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDraftConfirm = false }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun EmptyScannerCard() {
    val s = appStrings()
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = appCardTonalElevation(),
        border = appCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DocumentScanner,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp)
                )
            }
            Text(
                text = s.scannerEmptyTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = s.scannerEmptyDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DraftDocumentCard(
    title: String,
    pages: List<ScanPageItem>,
    onRenameClick: () -> Unit,
    onEditPage: (ScanPageItem) -> Unit,
    onMoveLeft: (Int) -> Unit,
    onMoveRight: (Int) -> Unit,
    onDeletePage: (ScanPageItem) -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onClearDraft: () -> Unit
) {
    val s = appStrings()
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = appCardTonalElevation(),
        border = appCardBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Document Name + Rename + Clear
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.scannerDraftTitle(pages.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable(onClick = onRenameClick)
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = "$title.pdf",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.DriveFileRenameOutline,
                            contentDescription = s.scannerRenameDocDesc,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(onClick = onClearDraft) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = s.scannerClearDraftDesc,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Horizontal page strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                itemsIndexed(pages, key = { _, p -> p.id }) { index, page ->
                    DraftPageThumbnailCard(
                        page = page,
                        pageNumber = index + 1,
                        canMoveLeft = index > 0,
                        canMoveRight = index < pages.lastIndex,
                        onEdit = { onEditPage(page) },
                        onMoveLeft = { onMoveLeft(index) },
                        onMoveRight = { onMoveRight(index) },
                        onDelete = { onDeletePage(page) }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Save & Share buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSavePdf,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("scanner_save_pdf_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = s.scannerSavePdfBtn,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onSharePdf,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("scanner_share_draft_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = s.share,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DraftPageThumbnailCard(
    page: ScanPageItem,
    pageNumber: Int,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onEdit: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onDelete: () -> Unit
) {
    val s = appStrings()
    var thumb by remember(page.id, page.edits) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(page.id, page.file.absolutePath, page.edits) {
        thumb = withContext(Dispatchers.IO) {
            ScannerImageProcessor.renderEditedBitmap(page.file, page.edits, maxEdge = 480)
        }
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.width(142.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .background(Color(0xFF1F2430))
                    .clickable(onClick = onEdit),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumb
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = s.scannerPageDesc(pageNumber),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Page badge
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = "$pageNumber",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // Delete icon
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = CircleShape,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = s.scannerDeletePageDesc(pageNumber),
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                // Edit pill
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .clickable(onClick = onEdit)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = s.edit,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Reorder bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMoveLeft,
                    enabled = canMoveLeft
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = s.scannerMoveLeftDesc,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = s.scanFilterLabel(page.edits.filter),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                IconButton(
                    onClick = onMoveRight,
                    enabled = canMoveRight
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = s.scannerMoveRightDesc,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedScanDocCard(
    doc: SavedScanDocument,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onSaveCopy: () -> Unit,
    onDelete: () -> Unit
) {
    val s = appStrings()
    val lang = appLanguage()
    var thumb by remember(doc.file.absolutePath, doc.lastModified) { mutableStateOf<Bitmap?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(doc.file.absolutePath, doc.lastModified) {
        thumb = ScannerImageProcessor.renderPdfThumbnail(doc.file, widthPx = 140)
    }

    val dateStr = remember(doc.lastModified, lang) {
        SimpleDateFormat("dd MMM yyyy, HH:mm", lang.locale).format(Date(doc.lastModified))
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = appCardTonalElevation(),
        border = appCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 52.dp, height = 68.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumb
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = doc.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "${doc.name}.pdf",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${doc.pageCount} ${s.pagesLabel}  •  ${ScannerImageProcessor.formatFileSize(doc.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onShare) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "${s.share} ${doc.name}",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = s.scannerMenuMoreDesc
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(s.scannerMenuRename, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onRename()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(s.scannerMenuSaveToDevice, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onSaveCopy()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(s.delete, color = MaterialTheme.colorScheme.error, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RenameDialog(
    title: String,
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = appStrings()
    var nameText by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            OutlinedTextField(
                value = nameText,
                onValueChange = { nameText = it },
                label = { Text(s.scannerFileNameLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                suffix = { Text(".pdf") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scanner_rename_input")
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(nameText) },
                enabled = nameText.isNotBlank()
            ) {
                Text(s.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

