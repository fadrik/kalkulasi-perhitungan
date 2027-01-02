package com.example.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Thread-safe wrapper around [PdfRenderer] and its backing [ParcelFileDescriptor].
 * Serializes page rendering and closing so disposing a viewer cannot race with an in-flight
 * background render, always closes opened pages, and caps bitmap dimensions to prevent OOM.
 */
class PdfDocumentSession private constructor(
    private val pfd: ParcelFileDescriptor,
    private val renderer: PdfRenderer
) : Closeable {

    private val lock = Any()

    @Volatile
    private var closed = false

    val pageCount: Int = renderer.pageCount

    fun renderPage(index: Int, maxEdgePx: Int = DEFAULT_MAX_EDGE_PX): Bitmap? {
        synchronized(lock) {
            if (closed || index < 0 || index >= pageCount) return null
            val page = renderer.openPage(index)
            try {
                val width = page.width.coerceAtLeast(1)
                val height = page.height.coerceAtLeast(1)
                val baseScale = 2f
                val maxDimension = max(width * baseScale, height * baseScale)
                val scale = if (maxDimension > maxEdgePx) {
                    maxEdgePx.toFloat() / max(width, height).toFloat()
                } else {
                    baseScale
                }
                val bmpWidth = (width * scale).roundToInt().coerceAtLeast(1)
                val bmpHeight = (height * scale).roundToInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                return bitmap
            } finally {
                runCatching { page.close() }
            }
        }
    }

    override fun close() {
        synchronized(lock) {
            if (closed) return
            closed = true
            runCatching { renderer.close() }
            runCatching { pfd.close() }
        }
    }

    fun closeAsync() {
        closeScope.launch { close() }
    }

    companion object {
        const val DEFAULT_MAX_EDGE_PX = 2400
        private val closeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        suspend fun openFile(file: File): Result<PdfDocumentSession> = withContext(Dispatchers.IO) {
            runCatching {
                val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val session = try {
                    PdfDocumentSession(pfd, PdfRenderer(pfd))
                } catch (t: Throwable) {
                    runCatching { pfd.close() }
                    throw t
                }
                if (!isActive) {
                    session.close()
                }
                session
            }
        }

        suspend fun openUri(
            context: Context,
            uri: Uri,
            errorMessage: String
        ): Result<PdfDocumentSession> = withContext(Dispatchers.IO) {
            runCatching {
                val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    ?: throw IllegalStateException(errorMessage)
                val session = try {
                    PdfDocumentSession(pfd, PdfRenderer(pfd))
                } catch (t: Throwable) {
                    runCatching { pfd.close() }
                    throw t
                }
                if (!isActive) {
                    session.close()
                }
                session
            }
        }
    }
}
