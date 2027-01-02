package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

enum class ScanFilter(val label: String) {
    ORIGINAL("Asli"),
    MAGIC("Cerah HD"),
    DOCUMENT("Dokumen"),
    GRAYSCALE("Abu-abu")
}

data class ScanPageEdits(
    val rotationDegrees: Int = 0,
    val filter: ScanFilter = ScanFilter.ORIGINAL,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f
) {
    val hasCrop: Boolean
        get() = cropLeft > 0.005f || cropTop > 0.005f || cropRight < 0.995f || cropBottom < 0.995f
}

data class ScanPageItem(
    val id: String = UUID.randomUUID().toString(),
    val file: File,
    val edits: ScanPageEdits = ScanPageEdits()
)

data class SavedScanDocument(
    val file: File,
    val name: String,
    val sizeBytes: Long,
    val pageCount: Int,
    val lastModified: Long
)

object ScannerImageProcessor {

    private const val PAGES_DIR = "scanner/pages"
    private const val SAVED_DIR = "scanner/saved"
    private const val TEMP_DIR = "scanner_temp"
    private const val SHARE_CACHE_DIR = "pdf"

    fun getPagesDir(context: Context): File =
        File(context.filesDir, PAGES_DIR).apply { mkdirs() }

    fun getSavedDir(context: Context): File =
        File(context.filesDir, SAVED_DIR).apply { mkdirs() }

    fun createTempCameraFile(context: Context): File {
        val dir = File(context.cacheDir, TEMP_DIR).apply { mkdirs() }
        return File(dir, "cam_${System.currentTimeMillis()}.jpg")
    }

    fun getFileProviderUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun defaultDocumentName(): String {
        val fmt = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
        return "Scan_${fmt.format(Date())}"
    }

    fun sanitizeFileName(raw: String): String {
        val cleaned = raw
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .trim()
            .replace(Regex("[\\\\/:*?\"<>|]+"), "_")
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned.ifEmpty { defaultDocumentName() }.take(80)
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun buildColorMatrix(edits: ScanPageEdits): ColorMatrix {
        val result = ColorMatrix()

        when (edits.filter) {
            ScanFilter.ORIGINAL -> {
                // Identity
            }
            ScanFilter.GRAYSCALE -> {
                val gray = ColorMatrix().apply { setSaturation(0f) }
                result.postConcat(gray)
            }
            ScanFilter.DOCUMENT -> {
                val gray = ColorMatrix().apply { setSaturation(0f) }
                result.postConcat(gray)
                val docContrast = 1.45f
                val docBrightness = 14f
                val t = (1f - docContrast) * 127.5f + docBrightness
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            docContrast, 0f, 0f, 0f, t,
                            0f, docContrast, 0f, 0f, t,
                            0f, 0f, docContrast, 0f, t,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            ScanFilter.MAGIC -> {
                val sat = ColorMatrix().apply { setSaturation(1.16f) }
                result.postConcat(sat)
                val mc = 1.16f
                val mb = 10f
                val t = (1f - mc) * 127.5f + mb
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            mc, 0f, 0f, 0f, t,
                            0f, mc, 0f, 0f, t,
                            0f, 0f, mc, 0f, t,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
        }

        val c = edits.contrast
        val b = edits.brightness
        if (c != 1f || b != 0f) {
            val t = (1f - c) * 127.5f + b
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        return result
    }

    suspend fun importImageUriToPageFile(context: Context, uri: Uri, maxEdge: Int = 2000): File? =
        withContext(Dispatchers.IO) {
            runCatching {
                val orientation = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    } ?: ExifInterface.ORIENTATION_NORMAL
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

                val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@runCatching null

                val rotated = applyExifOrientation(raw, orientation)
                val scaled = scaleDownIfNeeded(rotated, maxEdge)

                val outFile = File(getPagesDir(context), "page_${UUID.randomUUID()}.jpg")
                FileOutputStream(outFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 92, out)
                }
                if (scaled !== rotated) scaled.recycle()
                if (rotated !== raw) rotated.recycle()
                raw.recycle()
                outFile
            }.getOrNull()
        }

    suspend fun importCameraFileToPageFile(context: Context, tempFile: File): File? =
        withContext(Dispatchers.IO) {
            if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null
            val uri = Uri.fromFile(tempFile)
            val result = importImageUriToPageFile(context, uri)
            runCatching { tempFile.delete() }
            result
        }

    fun loadBitmap(file: File, maxEdge: Int = 1200): Bitmap? {
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    fun rotateBitmap(bitmap: Bitmap, degrees: Int): Bitmap {
        val norm = ((degrees % 360) + 360) % 360
        if (norm == 0) return bitmap
        val matrix = Matrix().apply { postRotate(norm.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun renderEditedBitmap(file: File, edits: ScanPageEdits, maxEdge: Int = 1800): Bitmap? {
        val loaded = loadBitmap(file, maxEdge) ?: return null
        val rotated = rotateBitmap(loaded, edits.rotationDegrees)
        if (rotated !== loaded) loaded.recycle()

        val safeCropLeft = edits.cropLeft.coerceIn(0f, 0.9f)
        val safeCropTop = edits.cropTop.coerceIn(0f, 0.9f)
        val safeCropRight = edits.cropRight.coerceIn(safeCropLeft + 0.08f, 1f)
        val safeCropBottom = edits.cropBottom.coerceIn(safeCropTop + 0.08f, 1f)

        val left = (safeCropLeft * rotated.width).roundToInt()
        val top = (safeCropTop * rotated.height).roundToInt()
        val right = (safeCropRight * rotated.width).roundToInt()
        val bottom = (safeCropBottom * rotated.height).roundToInt()

        val cropW = (right - left).coerceAtLeast(1)
        val cropH = (bottom - top).coerceAtLeast(1)

        val cropped = if (edits.hasCrop) {
            Bitmap.createBitmap(rotated, left, top, cropW, cropH).also {
                if (it !== rotated) rotated.recycle()
            }
        } else {
            rotated
        }

        val needsColor = edits.filter != ScanFilter.ORIGINAL ||
            edits.brightness != 0f ||
            edits.contrast != 1f
        if (!needsColor) return cropped

        val filtered = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(filtered)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildColorMatrix(edits))
        }
        canvas.drawBitmap(cropped, 0f, 0f, paint)
        cropped.recycle()
        return filtered
    }

    suspend fun generatePdfFromPages(
        context: Context,
        pages: List<ScanPageItem>,
        documentTitle: String,
        saveToLibrary: Boolean
    ): Result<SavedScanDocument> = withContext(Dispatchers.IO) {
        runCatching {
            require(pages.isNotEmpty()) { "Tambahkan minimal 1 halaman terlebih dahulu." }
            val safeBase = sanitizeFileName(documentTitle)
            val targetDir = if (saveToLibrary) {
                getSavedDir(context)
            } else {
                File(context.cacheDir, SHARE_CACHE_DIR).apply { mkdirs() }
            }

            var outFile = File(targetDir, "$safeBase.pdf")
            if (saveToLibrary) {
                var counter = 1
                while (outFile.exists()) {
                    outFile = File(targetDir, "${safeBase}_$counter.pdf")
                    counter++
                }
            }

            val pdf = PdfDocument()
            try {
                pages.forEachIndexed { index, pageItem ->
                    val bmp = renderEditedBitmap(pageItem.file, pageItem.edits, maxEdge = 1800)
                        ?: throw IllegalStateException("Gagal memproses halaman ${index + 1}.")
                    try {
                        val isLandscape = bmp.width > bmp.height
                        val pageW = if (isLandscape) 842 else 595
                        val pageH = if (isLandscape) 595 else 842
                        val margin = 16f

                        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create()
                        val page = pdf.startPage(pageInfo)
                        val canvas = page.canvas
                        canvas.drawColor(Color.WHITE)

                        val availW = pageW - margin * 2f
                        val availH = pageH - margin * 2f
                        val scale = minOf(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
                        val drawW = bmp.width * scale
                        val drawH = bmp.height * scale
                        val dx = (pageW - drawW) / 2f
                        val dy = (pageH - drawH) / 2f
                        val dest = RectF(dx, dy, dx + drawW, dy + drawH)
                        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                        canvas.drawBitmap(bmp, null, dest, paint)
                        pdf.finishPage(page)
                    } finally {
                        bmp.recycle()
                    }
                }

                FileOutputStream(outFile).use { out ->
                    pdf.writeTo(out)
                }
            } finally {
                pdf.close()
            }

            SavedScanDocument(
                file = outFile,
                name = outFile.nameWithoutExtension,
                sizeBytes = outFile.length(),
                pageCount = pages.size,
                lastModified = outFile.lastModified()
            )
        }
    }

    suspend fun loadSavedDocuments(context: Context): List<SavedScanDocument> =
        withContext(Dispatchers.IO) {
            val dir = getSavedDir(context)
            val files = dir.listFiles { f -> f.isFile && f.extension.equals("pdf", ignoreCase = true) }
                ?: return@withContext emptyList()
            files.sortedByDescending { it.lastModified() }.map { f ->
                val count = readPdfPageCount(f)
                SavedScanDocument(
                    file = f,
                    name = f.nameWithoutExtension,
                    sizeBytes = f.length(),
                    pageCount = count,
                    lastModified = f.lastModified()
                )
            }
        }

    fun renameSavedDocument(context: Context, file: File, newBaseName: String): Result<File> =
        runCatching {
            val safe = sanitizeFileName(newBaseName)
            val dir = getSavedDir(context)
            val target = File(dir, "$safe.pdf")
            if (target.absolutePath == file.absolutePath) return@runCatching file
            if (target.exists()) throw IllegalStateException("Nama file \"$safe\" sudah ada.")
            if (!file.renameTo(target)) throw IllegalStateException("Gagal mengganti nama file.")
            target
        }

    fun deleteSavedDocument(file: File): Boolean = runCatching { file.delete() }.getOrDefault(false)

    suspend fun renderPdfThumbnail(file: File, widthPx: Int = 180): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (renderer.pageCount <= 0) return@runCatching null
                        val page = renderer.openPage(0)
                        try {
                            val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                            val w = widthPx.coerceAtLeast(64)
                            val h = (w * ratio).roundToInt().coerceAtLeast(64)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp
                        } finally {
                            runCatching { page.close() }
                        }
                    }
                }
            }.getOrNull()
        }

    fun sharePdfFile(context: Context, file: File) {
        val uri = getFileProviderUri(context, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Bagikan Dokumen PDF"))
        }
    }

    suspend fun copyPdfToUri(context: Context, sourceFile: File, targetUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val out = context.contentResolver.openOutputStream(targetUri)
                    ?: throw IllegalStateException("Tidak dapat menulis ke lokasi tujuan.")
                out.use { outputStream ->
                    sourceFile.inputStream().use { inputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                Unit
            }
        }

    private fun readPdfPageCount(file: File): Int = runCatching {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { it.pageCount }
        }
    }.getOrDefault(1)

    private fun calculateInSampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        while ((largest / inSampleSize) > maxEdge) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / largest.toFloat()
        val w = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }
}
