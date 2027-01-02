package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.MAX_PDF_HISTORY_ITEMS
import com.example.domain.PdfDocumentSession
import com.example.domain.PdfHistoryEntry
import com.example.domain.PdfHistoryManager
import com.example.domain.ScannerImageProcessor
import com.example.ui.components.CompactSearchField
import com.example.ui.components.ExpressiveLoadingIndicator
import com.example.ui.components.appCardBorder
import com.example.ui.components.appCardTonalElevation
import com.example.ui.i18n.appLanguage
import com.example.ui.i18n.appStrings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    selectedUri: Uri?,
    onUriSelected: (Uri?) -> Unit,
    onOpenSettings: () -> Unit = {},
    contentWindowInsets: WindowInsets = WindowInsets.statusBars,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val s = appStrings()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var pageIndex by remember(selectedUri) { mutableIntStateOf(0) }
    var pageCount by remember(selectedUri) { mutableIntStateOf(0) }
    var renderedBitmap by remember(selectedUri, pageIndex) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(selectedUri, pageIndex) { mutableStateOf(selectedUri != null) }
    var errorMsg by remember(selectedUri) { mutableStateOf<String?>(null) }
    var scale by remember(selectedUri, pageIndex) { mutableFloatStateOf(1f) }
    var offset by remember(selectedUri, pageIndex) { mutableStateOf(Offset.Zero) }
    var pdfSession by remember(selectedUri) { mutableStateOf<PdfDocumentSession?>(null) }

    var historyEntries by remember { mutableStateOf<List<PdfHistoryEntry>>(emptyList()) }
    var renameTarget by remember { mutableStateOf<PdfHistoryEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<PdfHistoryEntry?>(null) }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    var viewerMenuExpanded by remember { mutableStateOf(false) }
    var exportTargetEntryId by rememberSaveable { mutableStateOf<String?>(null) }
    var exportFallbackUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var rawDocumentName by remember(selectedUri) { mutableStateOf<String?>(null) }

    BackHandler(enabled = selectedUri != null) {
        onUriSelected(null)
    }

    LaunchedEffect(Unit) {
        historyEntries = PdfHistoryManager.loadHistory(context)
    }

    val openPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onUriSelected(uri)
        }
    }

    val createPdfCopyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { targetUri ->
        val entryId = exportTargetEntryId
        val fallbackUri = exportFallbackUriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
        exportTargetEntryId = null
        exportFallbackUriString = null
        if (targetUri != null) {
            scope.launch {
                val entry = if (entryId != null) {
                    historyEntries.firstOrNull { it.id == entryId }
                        ?: PdfHistoryManager.loadHistory(context).firstOrNull { it.id == entryId }
                } else {
                    null
                }
                val res = when {
                    entry != null -> PdfHistoryManager.saveEntryCopyToUri(context, entry, targetUri)
                    fallbackUri != null -> PdfHistoryManager.saveRawUriCopyToUri(context, fallbackUri, targetUri)
                    else -> Result.failure(IllegalStateException(s.scannerSaveCopyError))
                }
                res.onSuccess {
                    snackbarHostState.showSnackbar(s.scannerSavedToDevice)
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: s.scannerSaveCopyError)
                }
            }
        }
    }

    val activeHistoryEntry = remember(selectedUri, historyEntries) {
        if (selectedUri == null) {
            null
        } else {
            val historyId = PdfHistoryManager.extractHistoryIdFromUri(context, selectedUri)
            if (historyId != null) {
                historyEntries.firstOrNull { it.id == historyId }
            } else {
                val key = selectedUri.toString()
                historyEntries.firstOrNull { it.sourceKey == key }
            }
        }
    }

    val topBarDocTitle = remember(selectedUri, activeHistoryEntry, rawDocumentName, s.pdfViewerTitle, s.pdfDefaultDocName) {
        when {
            selectedUri == null -> s.pdfViewerTitle
            activeHistoryEntry != null -> "${activeHistoryEntry.displayName}.pdf"
            else -> rawDocumentName ?: s.pdfDefaultDocName
        }
    }

    fun launchSaveEntry(entry: PdfHistoryEntry) {
        exportTargetEntryId = entry.id
        exportFallbackUriString = null
        val suggested = "${ScannerImageProcessor.sanitizeFileName(entry.displayName)}.pdf"
        createPdfCopyLauncher.launch(suggested)
    }

    fun launchSaveCurrent() {
        val entry = activeHistoryEntry
        if (entry != null) {
            launchSaveEntry(entry)
        } else if (selectedUri != null) {
            exportTargetEntryId = null
            exportFallbackUriString = selectedUri.toString()
            val suggested = "${ScannerImageProcessor.sanitizeFileName(rawDocumentName ?: s.pdfDefaultDocName)}.pdf"
            createPdfCopyLauncher.launch(suggested)
        }
    }

    fun shareCurrentPdf() {
        val entry = activeHistoryEntry
        if (entry != null) {
            PdfHistoryManager.shareHistoryEntry(context, entry, s.pdfShareDesc)
        } else if (selectedUri != null) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, selectedUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching {
                context.startActivity(Intent.createChooser(shareIntent, s.pdfShareDesc))
            }
        }
    }

    DisposableEffect(selectedUri) {
        onDispose {
            val toClose = pdfSession
            pdfSession = null
            toClose?.closeAsync()
        }
    }

    LaunchedEffect(selectedUri, s.pdfDefaultDocName) {
        if (selectedUri == null) {
            rawDocumentName = null
            pageCount = 0
            renderedBitmap = null
            errorMsg = null
            isLoading = false
            return@LaunchedEffect
        }

        isLoading = true
        errorMsg = null
        renderedBitmap = null

        val resolvedName = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.query(selectedUri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
                }
            }.getOrNull() ?: s.pdfDefaultDocName
        }
        rawDocumentName = resolvedName

        val openResult = PdfDocumentSession.openUri(context, selectedUri, s.pdfOpenError)
        try {
            openResult.onSuccess { session ->
                if (pdfSession !== null && pdfSession !== session) {
                    pdfSession?.closeAsync()
                }
                pdfSession = session
                pageCount = session.pageCount
                pageIndex = 0
                if (pageCount == 0) {
                    errorMsg = s.pdfNoPagesError
                    isLoading = false
                } else {
                    historyEntries = PdfHistoryManager.recordOpenedPdf(
                        context = context,
                        uri = selectedUri,
                        rawDisplayName = resolvedName,
                        pageCount = session.pageCount
                    )
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                errorMsg = err.message ?: s.pdfOpenError
                isLoading = false
            }
        } catch (ce: CancellationException) {
            openResult.getOrNull()?.let { leaked ->
                if (pdfSession !== leaked) leaked.closeAsync()
            }
            throw ce
        }
    }

    LaunchedEffect(pdfSession, pageIndex) {
        val session = pdfSession ?: return@LaunchedEffect
        if (pageIndex < 0 || pageIndex >= session.pageCount) return@LaunchedEffect
        isLoading = true
        val renderResult = withContext(Dispatchers.IO) {
            runCatching { session.renderPage(pageIndex) }
        }
        renderResult.onSuccess { bmp ->
            renderedBitmap = bmp
            if (bmp == null) {
                errorMsg = s.pdfRenderError
            }
            isLoading = false
        }.onFailure { err ->
            if (err is CancellationException) throw err
            errorMsg = err.message ?: s.pdfRenderError
            isLoading = false
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = contentWindowInsets,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = topBarDocTitle,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (selectedUri != null && pageCount > 0) {
                                s.pdfPageOf(pageIndex + 1, pageCount)
                            } else {
                                s.pdfViewerSubtitle
                            },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (selectedUri != null) {
                        IconButton(
                            onClick = { shareCurrentPdf() },
                            modifier = Modifier.testTag("pdf_tab_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = s.pdfShareDesc,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { viewerMenuExpanded = true },
                                modifier = Modifier.testTag("pdf_tab_more_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = s.pdfHistoryMoreOptionsDesc,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            DropdownMenu(
                                expanded = viewerMenuExpanded,
                                onDismissRequest = { viewerMenuExpanded = false }
                            ) {
                                if (activeHistoryEntry != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                s.scannerMenuRename,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null)
                                        },
                                        onClick = {
                                            viewerMenuExpanded = false
                                            renameTarget = activeHistoryEntry
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            s.scannerMenuSaveToDevice,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Download, contentDescription = null)
                                    },
                                    onClick = {
                                        viewerMenuExpanded = false
                                        launchSaveCurrent()
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            s.pdfHistoryHistoryDesc,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.History, contentDescription = null)
                                    },
                                    onClick = {
                                        viewerMenuExpanded = false
                                        onUriSelected(null)
                                    }
                                )
                            }
                        }
                        IconButton(
                            onClick = { onUriSelected(null) },
                            modifier = Modifier.testTag("pdf_tab_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = s.pdfCloseDesc,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("pdf_settings_button")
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
        },
        floatingActionButton = {
            if (selectedUri == null) {
                ExtendedFloatingActionButton(
                    onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null
                        )
                    },
                    text = {
                        Text(
                            text = s.pdfPickFabLabel,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("pdf_pick_file_button")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (selectedUri == null) {
                if (historyEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = appCardTonalElevation(),
                            border = appCardBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PictureAsPdf,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                                Text(
                                    text = s.pdfEmptyTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = s.pdfEmptyDesc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 680.dp)
                                .testTag("pdf_history_list"),
                            contentPadding = PaddingValues(
                                start = 6.dp,
                                end = 6.dp,
                                top = 6.dp,
                                bottom = 92.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(key = "history_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = s.pdfHistorySectionTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = s.pdfHistoryCountBadge(historyEntries.size, MAX_PDF_HISTORY_ITEMS),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = { showClearAllConfirm = true },
                                        modifier = Modifier.testTag("pdf_history_clear_all")
                                    ) {
                                        Text(
                                            text = s.pdfHistoryClearAllBtn,
                                            color = MaterialTheme.colorScheme.error,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            item(key = "history_search") {
                                CompactSearchField(
                                    query = searchQuery,
                                    onQueryChange = { searchQuery = it },
                                    placeholder = s.pdfHistorySearchPlaceholder,
                                    clearDescription = s.clearSearchDesc,
                                    testTag = "pdf_history_search_input"
                                )
                            }

                            val trimmedQuery = searchQuery.trim()
                            val filteredHistory = if (trimmedQuery.isEmpty()) {
                                historyEntries
                            } else {
                                historyEntries.filter {
                                    it.displayName.contains(trimmedQuery, ignoreCase = true)
                                }
                            }

                            if (filteredHistory.isEmpty() && trimmedQuery.isNotEmpty()) {
                                item(key = "history_search_empty") {
                                    Surface(
                                        shape = MaterialTheme.shapes.large,
                                        color = MaterialTheme.colorScheme.surface,
                                        tonalElevation = appCardTonalElevation(),
                                        border = appCardBorder(),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = s.pdfHistorySearchEmpty(trimmedQuery),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 28.dp)
                                        )
                                    }
                                }
                            } else {
                                items(filteredHistory, key = { it.id }) { entry ->
                                    PdfHistoryCard(
                                        entry = entry,
                                        onOpen = {
                                            val openUri = PdfHistoryManager.getHistoryOpenUri(context, entry)
                                            onUriSelected(openUri)
                                        },
                                        onShare = {
                                            PdfHistoryManager.shareHistoryEntry(context, entry, s.pdfShareDesc)
                                        },
                                        onRename = { renameTarget = entry },
                                        onSaveCopy = { launchSaveEntry(entry) },
                                        onDelete = { deleteTarget = entry }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .pointerInput(pageIndex, selectedUri) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = newScale
                                offset = if (newScale <= 1f) Offset.Zero else offset + pan
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        errorMsg != null -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Text(
                                    text = errorMsg ?: "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                                Button(onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) }) {
                                    Text(
                                        text = s.pdfPickAnotherBtn,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        isLoading -> ExpressiveLoadingIndicator(contained = true)
                        renderedBitmap != null -> {
                            Surface(
                                shadowElevation = 6.dp,
                                color = Color.White,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp)
                                    .graphicsLayer(
                                        scaleX = scale,
                                        scaleY = scale,
                                        translationX = offset.x,
                                        translationY = offset.y
                                    )
                            ) {
                                Image(
                                    bitmap = renderedBitmap!!.asImageBitmap(),
                                    contentDescription = s.pdfPageImageDesc(pageIndex + 1),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    FloatingActionButton(
                        onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .testTag("pdf_tab_open_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = s.pdfPickAnotherBtn
                        )
                    }
                }

                // Multi-page control bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (pageIndex > 0) pageIndex-- },
                            enabled = pageIndex > 0,
                            modifier = Modifier.testTag("pdf_tab_prev_page")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.pdfPrevPageDesc)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (pageCount > 0) "${pageIndex + 1} / $pageCount" else "-",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (scale > 1.05f) {
                                Spacer(Modifier.width(6.dp))
                                IconButton(
                                    onClick = {
                                        scale = 1f
                                        offset = Offset.Zero
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ZoomOutMap,
                                        contentDescription = s.pdfResetZoomDesc,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { if (pageIndex < pageCount - 1) pageIndex++ },
                            enabled = pageIndex < pageCount - 1,
                            modifier = Modifier.testTag("pdf_tab_next_page")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = s.pdfNextPageDesc)
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        PdfRenameDialog(
            title = s.pdfHistoryRenameTitle,
            initialName = target.displayName,
            onConfirm = { newName ->
                renameTarget = null
                scope.launch {
                    PdfHistoryManager.renameEntry(context, target.id, newName)
                        .onSuccess { updated ->
                            historyEntries = updated
                            snackbarHostState.showSnackbar(s.pdfHistoryRenamedMsg)
                        }
                        .onFailure { err ->
                            snackbarHostState.showSnackbar(err.message ?: s.scannerRenameError)
                        }
                }
            },
            onDismiss = { renameTarget = null }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(s.pdfHistoryDeleteTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = { Text(s.pdfHistoryDeleteMsg(target.displayName)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTarget = null
                        scope.launch {
                            historyEntries = PdfHistoryManager.deleteEntry(context, target.id)
                            snackbarHostState.showSnackbar(s.pdfHistoryRemovedMsg)
                        }
                    }
                ) {
                    Text(s.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(s.cancel)
                }
            }
        )
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            title = { Text(s.pdfHistoryClearAllTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = { Text(s.pdfHistoryClearAllMsg) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearAllConfirm = false
                        scope.launch {
                            historyEntries = PdfHistoryManager.clearAll(context)
                        }
                    }
                ) {
                    Text(s.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) {
                    Text(s.cancel)
                }
            }
        )
    }
}

@Composable
private fun PdfHistoryCard(
    entry: PdfHistoryEntry,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onSaveCopy: () -> Unit,
    onDelete: () -> Unit
) {
    val s = appStrings()
    val lang = appLanguage()
    var thumb by remember(entry.file.absolutePath) { mutableStateOf<Bitmap?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(entry.file.absolutePath) {
        thumb = ScannerImageProcessor.renderPdfThumbnail(entry.file, widthPx = 140)
    }

    val dateStr = remember(entry.openedAt, lang) {
        SimpleDateFormat("dd MMM yyyy, HH:mm", lang.locale).format(Date(entry.openedAt))
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = appCardTonalElevation(),
        border = appCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("pdf_history_item_${entry.id}")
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
                        contentDescription = entry.displayName,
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
                    text = "${entry.displayName}.pdf",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.pageCount} ${s.pagesLabel}  •  ${ScannerImageProcessor.formatFileSize(entry.sizeBytes)}",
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

            IconButton(
                onClick = onShare,
                modifier = Modifier.testTag("pdf_history_share_${entry.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "${s.share} ${entry.displayName}",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("pdf_history_more_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = s.pdfHistoryMoreOptionsDesc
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
                        text = {
                            Text(
                                s.delete,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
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
private fun PdfRenameDialog(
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
                    .testTag("pdf_rename_input")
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
