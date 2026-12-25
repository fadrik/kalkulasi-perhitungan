package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.i18n.appStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

sealed interface PdfSource {
    data class LocalFile(val file: File, val title: String) : PdfSource
    data class DocumentUri(val uri: Uri, val title: String = "Dokumen PDF") : PdfSource
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerDialog(
    initialSource: PdfSource,
    onDismiss: () -> Unit,
    onPrint: (() -> Unit)? = null,
    onShareFile: ((File) -> Unit)? = null
) {
    val context = LocalContext.current
    val s = appStrings()
    var activeSource by remember(initialSource) { mutableStateOf(initialSource) }
    var pageIndex by remember(activeSource) { mutableIntStateOf(0) }
    var pageCount by remember(activeSource) { mutableIntStateOf(0) }
    var renderedBitmap by remember(activeSource, pageIndex) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(activeSource, pageIndex) { mutableStateOf(true) }
    var errorMsg by remember(activeSource) { mutableStateOf<String?>(null) }

    var scale by remember(activeSource, pageIndex) { mutableFloatStateOf(1f) }
    var offset by remember(activeSource, pageIndex) { mutableStateOf(Offset.Zero) }

    val openPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            activeSource = PdfSource.DocumentUri(uri, s.pdfDefaultDocName)
        }
    }

    var rendererHolder by remember(activeSource) { mutableStateOf<Pair<ParcelFileDescriptor, PdfRenderer>?>(null) }

    DisposableEffect(activeSource) {
        onDispose {
            runCatching { rendererHolder?.second?.close() }
            runCatching { rendererHolder?.first?.close() }
            rendererHolder = null
        }
    }

    LaunchedEffect(activeSource) {
        isLoading = true
        errorMsg = null
        renderedBitmap = null
        withContext(Dispatchers.IO) {
            runCatching {
                val pfd = when (val src = activeSource) {
                    is PdfSource.LocalFile -> ParcelFileDescriptor.open(src.file, ParcelFileDescriptor.MODE_READ_ONLY)
                    is PdfSource.DocumentUri -> context.contentResolver.openFileDescriptor(src.uri, "r")
                        ?: throw IllegalStateException(s.pdfOpenError)
                }
                val renderer = PdfRenderer(pfd)
                pfd to renderer
            }.onSuccess { pair ->
                rendererHolder = pair
                pageCount = pair.second.pageCount
                pageIndex = 0
                if (pageCount == 0) {
                    errorMsg = s.pdfNoPagesError
                    isLoading = false
                }
            }.onFailure { err ->
                errorMsg = err.message ?: s.pdfOpenError
                isLoading = false
            }
        }
    }

    LaunchedEffect(rendererHolder, pageIndex) {
        val renderer = rendererHolder?.second ?: return@LaunchedEffect
        if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@LaunchedEffect
        isLoading = true
        withContext(Dispatchers.IO) {
            runCatching {
                val page = renderer.openPage(pageIndex)
                val renderScale = 2
                val bitmap = Bitmap.createBitmap(
                    page.width * renderScale,
                    page.height * renderScale,
                    Bitmap.Config.ARGB_8888
                )
                bitmap.eraseColor(android.graphics.Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                bitmap
            }.onSuccess { bmp ->
                renderedBitmap = bmp
                isLoading = false
            }.onFailure { err ->
                errorMsg = err.message ?: s.pdfRenderError
                isLoading = false
            }
        }
    }

    val title = when (val src = activeSource) {
        is PdfSource.LocalFile -> src.title
        is PdfSource.DocumentUri -> src.title
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (pageCount > 0) {
                                Text(
                                    text = s.pdfPageOf(pageIndex + 1, pageCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("pdf_viewer_close")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = s.pdfCloseDesc)
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                            modifier = Modifier.testTag("pdf_viewer_open")
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = s.pdfPickAnotherBtn)
                        }
                        if (onShareFile != null && activeSource is PdfSource.LocalFile) {
                            IconButton(
                                onClick = { onShareFile((activeSource as PdfSource.LocalFile).file) },
                                modifier = Modifier.testTag("pdf_viewer_share")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = s.pdfShareDesc)
                            }
                        }
                        if (onPrint != null && activeSource is PdfSource.LocalFile) {
                            IconButton(
                                onClick = onPrint,
                                modifier = Modifier.testTag("pdf_viewer_print")
                            ) {
                                Icon(Icons.Rounded.Print, contentDescription = s.pdfPrintOrSaveDesc)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .pointerInput(pageIndex, activeSource) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = newScale
                                if (newScale <= 1f) {
                                    offset = Offset.Zero
                                } else {
                                    offset += pan
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        errorMsg != null -> {
                            Text(
                                text = errorMsg ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                        isLoading -> CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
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
                }

                // Bottom navigation bar for multi-page PDF + zoom reset
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (pageIndex > 0) pageIndex-- },
                            enabled = pageIndex > 0,
                            modifier = Modifier.testTag("pdf_prev_page")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.pdfPrevPageDesc)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (pageCount > 0) "${pageIndex + 1} / $pageCount" else "-",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (scale > 1.05f) {
                                Spacer(Modifier.width(8.dp))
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
                            modifier = Modifier.testTag("pdf_next_page")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = s.pdfNextPageDesc)
                        }
                    }
                }
            }
        }
    }
}
