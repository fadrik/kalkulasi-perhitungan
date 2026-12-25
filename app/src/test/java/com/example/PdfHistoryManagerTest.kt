package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.domain.MAX_PDF_HISTORY_ITEMS
import com.example.domain.PdfHistoryManager
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PdfHistoryManagerTest {

    private lateinit var context: Context

    @Before
    fun setUp() = runTest {
        context = ApplicationProvider.getApplicationContext()
        PdfHistoryManager.clearAll(context)
    }

    private fun createExternalSamplePdf(name: String): Uri {
        val tempFile = File(context.cacheDir, "$name.pdf")
        tempFile.writeText("%PDF-1.4\n%sample-$name\n")
        return Uri.fromFile(tempFile)
    }

    @Test
    fun openingMoreThan15PdfsCapsHistoryAt15AndDeletesOldestFiles() = runTest {
        val total = 18
        for (i in 1..total) {
            Thread.sleep(2)
            val uri = createExternalSamplePdf("doc_$i")
            PdfHistoryManager.recordOpenedPdf(
                context = context,
                uri = uri,
                rawDisplayName = "Dokumen $i.pdf",
                pageCount = i
            )
        }

        val loaded = PdfHistoryManager.loadHistory(context)
        assertEquals(MAX_PDF_HISTORY_ITEMS, loaded.size)
        assertEquals("Dokumen 18", loaded.first().displayName)
        assertEquals("Dokumen 4", loaded.last().displayName)

        val historyFiles = PdfHistoryManager.getHistoryDir(context).listFiles()?.toList().orEmpty()
        assertEquals(MAX_PDF_HISTORY_ITEMS, historyFiles.size)
    }

    @Test
    fun reopeningSamePdfMovesItToTopWithoutDuplicates() = runTest {
        val uri1 = createExternalSamplePdf("first")
        val uri2 = createExternalSamplePdf("second")

        PdfHistoryManager.recordOpenedPdf(context, uri1, "First.pdf", 2)
        Thread.sleep(5)
        PdfHistoryManager.recordOpenedPdf(context, uri2, "Second.pdf", 3)
        Thread.sleep(5)
        val afterReopen = PdfHistoryManager.recordOpenedPdf(context, uri1, "First.pdf", 2)

        assertEquals(2, afterReopen.size)
        assertEquals("First", afterReopen[0].displayName)
        assertEquals("Second", afterReopen[1].displayName)
    }

    @Test
    fun renameDeleteAndClearAllWorkPersistingCorrectly() = runTest {
        val uri1 = createExternalSamplePdf("spk")
        val uri2 = createExternalSamplePdf("invoice")

        PdfHistoryManager.recordOpenedPdf(context, uri1, "SPK Lama.pdf", 4)
        Thread.sleep(5)
        val initial = PdfHistoryManager.recordOpenedPdf(context, uri2, "Invoice.pdf", 1)
        val targetId = initial.first { it.displayName == "SPK Lama" }.id

        val renamed = PdfHistoryManager.renameEntry(context, targetId, "SPK Pajero Baru.pdf").getOrThrow()
        assertEquals("SPK Pajero Baru", renamed.first { it.id == targetId }.displayName)

        val reloaded = PdfHistoryManager.loadHistory(context)
        assertEquals("SPK Pajero Baru", reloaded.first { it.id == targetId }.displayName)

        val removedFile = reloaded.first { it.id == targetId }.file
        assertTrue(removedFile.exists())

        val afterDelete = PdfHistoryManager.deleteEntry(context, targetId)
        assertEquals(1, afterDelete.size)
        assertFalse(removedFile.exists())

        val afterClear = PdfHistoryManager.clearAll(context)
        assertTrue(afterClear.isEmpty())
        assertEquals(0, PdfHistoryManager.getHistoryDir(context).listFiles()?.size ?: 0)
    }
}
