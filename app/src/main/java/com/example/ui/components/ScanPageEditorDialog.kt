package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.ScanFilter
import com.example.domain.ScanPageEdits
import com.example.domain.ScanPageItem
import com.example.domain.ScannerImageProcessor
import com.example.ui.i18n.appStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.hypot

private enum class EditorTab {
    FILTER,
    CROP
}

private enum class CropHandle { NONE, TL, TR, BL, BR, MOVE }

@Composable
fun ScanPageEditorDialog(
    page: ScanPageItem,
    pageNumber: Int,
    onApply: (ScanPageEdits) -> Unit,
    onDismiss: () -> Unit
) {
    val s = appStrings()
    var edits by remember(page.id) { mutableStateOf(page.edits) }
    var activeTab by remember { mutableStateOf(EditorTab.FILTER) }
    var baseBitmap by remember(page.id) { mutableStateOf<Bitmap?>(null) }
    var rotatedBitmap by remember(page.id, edits.rotationDegrees) { mutableStateOf<Bitmap?>(null) }
    var activeHandle by remember { mutableStateOf(CropHandle.NONE) }
    var dragVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(page.id, page.file.absolutePath) {
        baseBitmap = withContext(Dispatchers.IO) {
            ScannerImageProcessor.loadBitmap(page.file, maxEdge = 1280)
        }
    }

    LaunchedEffect(baseBitmap, edits.rotationDegrees) {
        val src = baseBitmap ?: return@LaunchedEffect
        rotatedBitmap = withContext(Dispatchers.Default) {
            ScannerImageProcessor.rotateBitmap(src, edits.rotationDegrees)
        }
    }

    val colorFilter = remember(edits.filter, edits.brightness, edits.contrast) {
        val cm = ScannerImageProcessor.buildColorMatrix(edits)
        ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(cm.array))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = s.editorCancelDesc)
                        }
                        Text(
                            text = s.editorTitle(pageNumber),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { edits = ScanPageEdits() },
                            modifier = Modifier.testTag("editor_reset_button")
                        ) {
                            Text(s.reset, maxLines = 1, softWrap = false)
                        }
                        Spacer(Modifier.width(4.dp))
                        Button(
                            onClick = { onApply(edits) },
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("editor_apply_button")
                        ) {
                            Text(
                                text = s.apply,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Preview Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFF12151C))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = rotatedBitmap
                    if (bmp == null) {
                        CircularProgressIndicator(color = Color.White)
                    } else {
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            val boxW = constraints.maxWidth.toFloat()
                            val boxH = constraints.maxHeight.toFloat()
                            val imgRatio = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                            val boxRatio = boxW / boxH.coerceAtLeast(1f)
                            val drawW = if (imgRatio > boxRatio) boxW else boxH * imgRatio
                            val drawH = if (imgRatio > boxRatio) boxW / imgRatio else boxH
                            val drawWidthDp = with(androidx.compose.ui.platform.LocalDensity.current) { drawW.toDp() }
                            val drawHeightDp = with(androidx.compose.ui.platform.LocalDensity.current) { drawH.toDp() }

                            Box(
                                modifier = Modifier
                                    .size(width = drawWidthDp, height = drawHeightDp)
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = s.editorPreviewDesc(pageNumber),
                                    contentScale = ContentScale.FillBounds,
                                    colorFilter = colorFilter,
                                    modifier = Modifier.fillMaxSize()
                                )

                                if (activeTab == EditorTab.CROP) {
                                    CropOverlay(
                                        edits = edits,
                                        onCropChange = { l, t, r, b ->
                                            edits = edits.copy(
                                                cropLeft = l,
                                                cropTop = t,
                                                cropRight = r,
                                                cropBottom = b
                                            )
                                            dragVersion++
                                        },
                                        activeHandle = activeHandle,
                                        onHandleChange = { activeHandle = it }
                                    )
                                } else if (edits.hasCrop) {
                                    // Subtle dim preview of areas that will be cropped out
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val scrim = Color.Black.copy(alpha = 0.55f)
                                        val l = edits.cropLeft * size.width
                                        val t = edits.cropTop * size.height
                                        val r = edits.cropRight * size.width
                                        val b = edits.cropBottom * size.height
                                        drawRect(scrim, Offset.Zero, Size(size.width, t))
                                        drawRect(scrim, Offset(0f, b), Size(size.width, size.height - b))
                                        drawRect(scrim, Offset(0f, t), Size(l, b - t))
                                        drawRect(scrim, Offset(r, t), Size(size.width - r, b - t))
                                        drawRect(
                                            Color.White.copy(alpha = 0.7f),
                                            Offset(l, t),
                                            Size(r - l, b - t),
                                            style = Stroke(width = 2f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Rotate + Mode Tabs + Controls
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = activeTab == EditorTab.FILTER,
                                    onClick = { activeTab = EditorTab.FILTER },
                                    label = {
                                        Text(
                                            text = s.editorTabFilter,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                )
                                FilterChip(
                                    selected = activeTab == EditorTab.CROP,
                                    onClick = { activeTab = EditorTab.CROP },
                                    label = {
                                        Text(
                                            text = s.editorTabCrop,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Crop, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        edits = edits.copy(
                                            rotationDegrees = (edits.rotationDegrees + 270) % 360,
                                            cropLeft = 0f,
                                            cropTop = 0f,
                                            cropRight = 1f,
                                            cropBottom = 1f
                                        )
                                    },
                                    modifier = Modifier.testTag("editor_rotate_left")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = s.editorRotateLeftDesc)
                                }
                                IconButton(
                                    onClick = {
                                        edits = edits.copy(
                                            rotationDegrees = (edits.rotationDegrees + 90) % 360,
                                            cropLeft = 0f,
                                            cropTop = 0f,
                                            cropRight = 1f,
                                            cropBottom = 1f
                                        )
                                    },
                                    modifier = Modifier.testTag("editor_rotate_right")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = s.editorRotateRightDesc)
                                }
                            }
                        }

                        if (activeTab == EditorTab.FILTER) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ScanFilter.entries.forEach { filter ->
                                    FilterChip(
                                        selected = edits.filter == filter,
                                        onClick = { edits = edits.copy(filter = filter) },
                                        label = {
                                            Text(
                                                text = s.scanFilterLabel(filter),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        },
                                        modifier = Modifier.testTag("editor_filter_${filter.name.lowercase()}")
                                    )
                                }
                            }

                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(s.editorBrightnessLabel, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${edits.brightness.toInt()}", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                                Slider(
                                    value = edits.brightness,
                                    onValueChange = { edits = edits.copy(brightness = it) },
                                    valueRange = -60f..60f
                                )
                            }

                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(s.editorContrastLabel, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        String.format(java.util.Locale.US, "%.2fx", edits.contrast),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                                Slider(
                                    value = edits.contrast,
                                    onValueChange = { edits = edits.copy(contrast = it) },
                                    valueRange = 0.6f..1.8f
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = s.editorCropHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        edits = edits.copy(
                                            cropLeft = 0f,
                                            cropTop = 0f,
                                            cropRight = 1f,
                                            cropBottom = 1f
                                        )
                                    }
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.editorFullCropBtn, maxLines = 1, softWrap = false)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CropOverlay(
    edits: ScanPageEdits,
    onCropChange: (Float, Float, Float, Float) -> Unit,
    activeHandle: CropHandle,
    onHandleChange: (CropHandle) -> Unit
) {
    val latestEdits by androidx.compose.runtime.rememberUpdatedState(edits)
    val latestHandle by androidx.compose.runtime.rememberUpdatedState(activeHandle)
    val accent = MaterialTheme.colorScheme.primary

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        val e = latestEdits
                        val l = e.cropLeft * size.width
                        val t = e.cropTop * size.height
                        val r = e.cropRight * size.width
                        val b = e.cropBottom * size.height
                        val touchRadius = 64f
                        val picked = when {
                            hypot(start.x - l, start.y - t) <= touchRadius -> CropHandle.TL
                            hypot(start.x - r, start.y - t) <= touchRadius -> CropHandle.TR
                            hypot(start.x - l, start.y - b) <= touchRadius -> CropHandle.BL
                            hypot(start.x - r, start.y - b) <= touchRadius -> CropHandle.BR
                            start.x in l..r && start.y in t..b -> CropHandle.MOVE
                            else -> CropHandle.NONE
                        }
                        onHandleChange(picked)
                    },
                    onDragEnd = { onHandleChange(CropHandle.NONE) },
                    onDragCancel = { onHandleChange(CropHandle.NONE) },
                    onDrag = { change, drag ->
                        change.consume()
                        val e = latestEdits
                        val dx = drag.x / size.width.toFloat().coerceAtLeast(1f)
                        val dy = drag.y / size.height.toFloat().coerceAtLeast(1f)
                        val minSize = 0.15f
                        when (latestHandle) {
                            CropHandle.TL -> {
                                val nl = (e.cropLeft + dx).coerceIn(0f, e.cropRight - minSize)
                                val nt = (e.cropTop + dy).coerceIn(0f, e.cropBottom - minSize)
                                onCropChange(nl, nt, e.cropRight, e.cropBottom)
                            }
                            CropHandle.TR -> {
                                val nr = (e.cropRight + dx).coerceIn(e.cropLeft + minSize, 1f)
                                val nt = (e.cropTop + dy).coerceIn(0f, e.cropBottom - minSize)
                                onCropChange(e.cropLeft, nt, nr, e.cropBottom)
                            }
                            CropHandle.BL -> {
                                val nl = (e.cropLeft + dx).coerceIn(0f, e.cropRight - minSize)
                                val nb = (e.cropBottom + dy).coerceIn(e.cropTop + minSize, 1f)
                                onCropChange(nl, e.cropTop, e.cropRight, nb)
                            }
                            CropHandle.BR -> {
                                val nr = (e.cropRight + dx).coerceIn(e.cropLeft + minSize, 1f)
                                val nb = (e.cropBottom + dy).coerceIn(e.cropTop + minSize, 1f)
                                onCropChange(e.cropLeft, e.cropTop, nr, nb)
                            }
                            CropHandle.MOVE -> {
                                val w = e.cropRight - e.cropLeft
                                val h = e.cropBottom - e.cropTop
                                val nl = (e.cropLeft + dx).coerceIn(0f, 1f - w)
                                val nt = (e.cropTop + dy).coerceIn(0f, 1f - h)
                                onCropChange(nl, nt, nl + w, nt + h)
                            }
                            CropHandle.NONE -> Unit
                        }
                    }
                )
            }
    ) {
        val l = edits.cropLeft * size.width
        val t = edits.cropTop * size.height
        val r = edits.cropRight * size.width
        val b = edits.cropBottom * size.height
        val scrim = Color.Black.copy(alpha = 0.50f)

        drawRect(scrim, Offset.Zero, Size(size.width, t))
        drawRect(scrim, Offset(0f, b), Size(size.width, size.height - b))
        drawRect(scrim, Offset(0f, t), Size(l, b - t))
        drawRect(scrim, Offset(r, t), Size(size.width - r, b - t))

        // Border & rule of thirds
        drawRect(Color.White, Offset(l, t), Size(r - l, b - t), style = Stroke(width = 3f))
        val thirdW = (r - l) / 3f
        val thirdH = (b - t) / 3f
        val gridColor = Color.White.copy(alpha = 0.35f)
        drawLine(gridColor, Offset(l + thirdW, t), Offset(l + thirdW, b), strokeWidth = 1.5f)
        drawLine(gridColor, Offset(l + thirdW * 2, t), Offset(l + thirdW * 2, b), strokeWidth = 1.5f)
        drawLine(gridColor, Offset(l, t + thirdH), Offset(r, t + thirdH), strokeWidth = 1.5f)
        drawLine(gridColor, Offset(l, t + thirdH * 2), Offset(r, t + thirdH * 2), strokeWidth = 1.5f)

        // Corner handles
        val corners = listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b))
        corners.forEach { c ->
            drawCircle(Color.White, radius = 15f, center = c)
            drawCircle(accent, radius = 10f, center = c)
        }
    }
}
