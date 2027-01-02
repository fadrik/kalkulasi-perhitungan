package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

const val MAX_PDF_HISTORY_ITEMS = 15
const val MAX_PDF_HISTORY_FILE_BYTES = 50L * 1024L * 1024L

data class PdfHistoryEntry(
    val id: String,
    val displayName: String,
    val sourceKey: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val openedAt: Long,
    val file: File
)

object PdfHistoryManager {

    private const val HISTORY_DIR = "pdf_history"
    private const val PREFS_NAME = "pdf_viewer_history_prefs"
    private const val KEY_ENTRIES_JSON = "entries_json"
    private const val HISTORY_URI_SEGMENT = "pdf_history"

    fun getHistoryDir(context: Context): File =
        File(context.applicationContext.filesDir, HISTORY_DIR).apply { mkdirs() }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isHistoryUri(context: Context, uri: Uri): Boolean {
        val expectedAuthority = "${context.packageName}.fileprovider"
        if (uri.authority != expectedAuthority) return false
        val segments = uri.pathSegments
        return segments.size >= 2 && segments[segments.size - 2] == HISTORY_URI_SEGMENT
    }

    fun extractHistoryIdFromUri(context: Context, uri: Uri): String? {
        if (!isHistoryUri(context, uri)) return null
        return uri.lastPathSegment?.removeSuffix(".pdf")?.takeIf { it.isNotBlank() }
    }

    fun getHistoryOpenUri(context: Context, entry: PdfHistoryEntry): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", entry.file)

    fun getHistoryShareUri(context: Context, entry: PdfHistoryEntry): Uri {
        val fileTitle = "${ScannerImageProcessor.sanitizeFileName(entry.displayName)}.pdf"
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            entry.file,
            fileTitle
        )
    }

    suspend fun loadHistory(context: Context): List<PdfHistoryEntry> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val dir = getHistoryDir(appContext)
        val raw = prefs(appContext).getString(KEY_ENTRIES_JSON, null).orEmpty()
        if (raw.isBlank()) return@withContext emptyList()

        val loaded = parseEntriesJson(raw, dir)
            .filter { it.file.exists() && it.file.length() > 0L }
            .sortedByDescending { it.openedAt }

        val kept = loaded.take(MAX_PDF_HISTORY_ITEMS)
        val evicted = loaded.drop(MAX_PDF_HISTORY_ITEMS)
        evicted.forEach { runCatching { it.file.delete() } }

        if (kept.size != loaded.size) {
            saveEntriesJson(appContext, kept)
        }
        kept
    }

    suspend fun recordOpenedPdf(
        context: Context,
        uri: Uri,
        rawDisplayName: String,
        pageCount: Int
    ): List<PdfHistoryEntry> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val dir = getHistoryDir(appContext)
        val current = loadHistory(appContext).toMutableList()
        val now = System.currentTimeMillis()

        // Case 1: Re-opened directly from history
        val historyId = extractHistoryIdFromUri(appContext, uri)
        if (historyId != null) {
            val idx = current.indexOfFirst { it.id == historyId }
            if (idx >= 0) {
                val existing = current.removeAt(idx)
                current.add(0, existing.copy(openedAt = now, pageCount = pageCount.coerceAtLeast(existing.pageCount)))
                saveEntriesJson(appContext, current)
                return@withContext current
            }
        }

        // Case 2: Same external source URI already in history
        val sourceKey = uri.toString()
        val existingIdx = current.indexOfFirst { it.sourceKey == sourceKey && it.file.exists() }
        if (existingIdx >= 0) {
            val existing = current.removeAt(existingIdx)
            val refreshed = existing.copy(
                openedAt = now,
                pageCount = pageCount.coerceAtLeast(1)
            )
            current.add(0, refreshed)
            saveEntriesJson(appContext, current)
            return@withContext current
        }

        // Case 3: New external PDF — copy to local history storage so it stays available anytime
        val newId = UUID.randomUUID().toString()
        val destFile = File(dir, "$newId.pdf")
        val copied = runCatching {
            val input = appContext.contentResolver.openInputStream(uri)
                ?: return@runCatching false
            input.use { inStream ->
                FileOutputStream(destFile).use { outStream ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var totalBytes = 0L
                    while (true) {
                        val read = inStream.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_PDF_HISTORY_FILE_BYTES) {
                            return@runCatching false
                        }
                        outStream.write(buffer, 0, read)
                    }
                }
            }
            destFile.exists() && destFile.length() > 0L
        }.getOrDefault(false)

        if (!copied) {
            runCatching { destFile.delete() }
            return@withContext current
        }

        val sanitizedTitle = ScannerImageProcessor.sanitizeFileName(rawDisplayName)
        val resolvedPageCount = if (pageCount > 0) pageCount else readPdfPageCount(destFile)
        val newEntry = PdfHistoryEntry(
            id = newId,
            displayName = sanitizedTitle,
            sourceKey = sourceKey,
            pageCount = resolvedPageCount,
            sizeBytes = destFile.length(),
            openedAt = now,
            file = destFile
        )

        current.add(0, newEntry)
        val trimmed = current
            .sortedByDescending { it.openedAt }
            .take(MAX_PDF_HISTORY_ITEMS)
        val evicted = current
            .sortedByDescending { it.openedAt }
            .drop(MAX_PDF_HISTORY_ITEMS)
        evicted.forEach { runCatching { it.file.delete() } }

        saveEntriesJson(appContext, trimmed)
        trimmed
    }

    suspend fun renameEntry(
        context: Context,
        entryId: String,
        newName: String
    ): Result<List<PdfHistoryEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val appContext = context.applicationContext
            val sanitized = ScannerImageProcessor.sanitizeFileName(newName)
            val current = loadHistory(appContext).toMutableList()
            val index = current.indexOfFirst { it.id == entryId }
            require(index >= 0) { "Dokumen tidak ditemukan di riwayat." }

            current[index] = current[index].copy(displayName = sanitized)
            saveEntriesJson(appContext, current)
            current.toList()
        }
    }

    suspend fun deleteEntry(
        context: Context,
        entryId: String
    ): List<PdfHistoryEntry> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val current = loadHistory(appContext).toMutableList()
        val index = current.indexOfFirst { it.id == entryId }
        if (index >= 0) {
            val removed = current.removeAt(index)
            runCatching { removed.file.delete() }
            saveEntriesJson(appContext, current)
        }
        current.toList()
    }

    suspend fun clearAll(context: Context): List<PdfHistoryEntry> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val dir = getHistoryDir(appContext)
        dir.listFiles()?.forEach { runCatching { it.delete() } }
        prefs(appContext).edit().remove(KEY_ENTRIES_JSON).apply()
        emptyList()
    }

    suspend fun saveEntryCopyToUri(
        context: Context,
        entry: PdfHistoryEntry,
        targetUri: Uri
    ): Result<Unit> = ScannerImageProcessor.copyPdfToUri(context, entry.file, targetUri)

    suspend fun saveRawUriCopyToUri(
        context: Context,
        sourceUri: Uri,
        targetUri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(sourceUri)
                ?: throw IllegalStateException("Tidak dapat membaca dokumen sumber.")
            val output = context.contentResolver.openOutputStream(targetUri)
                ?: throw IllegalStateException("Tidak dapat menulis ke lokasi tujuan.")
            input.use { inStream ->
                output.use { outStream ->
                    inStream.copyTo(outStream)
                }
            }
            Unit
        }
    }

    fun shareHistoryEntry(context: Context, entry: PdfHistoryEntry, chooserTitle: String) {
        val shareUri = getHistoryShareUri(context, entry)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, shareUri)
            putExtra(Intent.EXTRA_SUBJECT, entry.displayName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, chooserTitle))
        }
    }

    private fun readPdfPageCount(file: File): Int = runCatching {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { it.pageCount }
        }
    }.getOrDefault(1)

    internal fun serializeEntriesJson(entries: List<PdfHistoryEntry>): String {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("displayName", entry.displayName)
                    put("sourceKey", entry.sourceKey)
                    put("pageCount", entry.pageCount)
                    put("sizeBytes", entry.sizeBytes)
                    put("openedAt", entry.openedAt)
                    put("fileName", entry.file.name)
                }
            )
        }
        return array.toString()
    }

    internal fun parseEntriesJson(raw: String, dir: File): List<PdfHistoryEntry> {
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val rawFileName = obj.optString("fileName").takeIf { it.isNotBlank() } ?: "$id.pdf"
                val safeFileName = File(rawFileName).name.takeIf { it.isNotBlank() && it != "." && it != ".." } ?: continue
                val file = File(dir, safeFileName)
                if (file.parentFile?.canonicalPath != dir.canonicalPath) continue
                add(
                    PdfHistoryEntry(
                        id = id,
                        displayName = obj.optString("displayName").ifBlank { "Dokumen PDF" },
                        sourceKey = obj.optString("sourceKey"),
                        pageCount = obj.optInt("pageCount", 1).coerceAtLeast(1),
                        sizeBytes = obj.optLong("sizeBytes", file.length()),
                        openedAt = obj.optLong("openedAt", file.lastModified()),
                        file = file
                    )
                )
            }
        }
    }

    private fun saveEntriesJson(context: Context, entries: List<PdfHistoryEntry>) {
        prefs(context).edit()
            .putString(KEY_ENTRIES_JSON, serializeEntriesJson(entries))
            .apply()
    }
}
