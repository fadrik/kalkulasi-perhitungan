package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.model.CreditSimulationResult
import com.example.model.JenisAsuransi
import java.io.File
import java.io.FileOutputStream

object SimulationPdfExporter {

    fun generatePdfFile(context: Context, result: CreditSimulationResult): File {
        val pdfDir = File(context.cacheDir, "pdf").apply { mkdirs() }
        val unitSuffix = result.unitDisplay.takeIf { it != "-" }
            ?.replace(Regex("[^a-zA-Z0-9]+"), "_")
            ?.trim('_')
            ?.take(24)
            ?.ifEmpty { "Unit" } ?: "Unit"
        val outFile = File(pdfDir, "Simulasi_Kredit_$unitSuffix.pdf")

        val pdf = PdfDocument()
        try {
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdf.startPage(pageInfo)
            drawSimulationPage(page.canvas, pageWidth.toFloat(), result)
            pdf.finishPage(page)

            FileOutputStream(outFile).use { out ->
                pdf.writeTo(out)
            }
        } finally {
            pdf.close()
        }
        return outFile
    }

    fun sharePdfFile(context: Context, pdfFile: File, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Bagikan File PDF"))
        }
    }

    fun printOrSavePdf(context: Context, result: CreditSimulationResult) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val unitSuffix = result.unitDisplay.takeIf { it != "-" }
            ?.replace(Regex("[^a-zA-Z0-9]+"), "_")
            ?.trim('_')
            ?.take(24)
            ?.ifEmpty { "Unit" } ?: "Unit"
        val jobName = "Simulasi_Kredit_$unitSuffix"

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val pdf = PdfDocument()
                try {
                    val pageWidth = 595 // A4 points
                    val pageHeight = 842
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
                    val page = pdf.startPage(pageInfo)
                    drawSimulationPage(page.canvas, pageWidth.toFloat(), result)
                    pdf.finishPage(page)

                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdf.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message ?: "Gagal membuat PDF")
                } finally {
                    pdf.close()
                }
            }
        }

        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .build()

        printManager.print(jobName, adapter, attributes)
    }

    private fun drawSimulationPage(canvas: Canvas, pageWidth: Float, result: CreditSimulationResult) {
        val margin = 36f
        val contentWidth = pageWidth - (margin * 2)
        var y = 38f

        val primaryColor = Color.rgb(30, 42, 120)
        val borderColor = Color.rgb(208, 214, 230)
        val altBgColor = Color.rgb(244, 246, 251)
        val textDark = Color.rgb(17, 24, 39)
        val textMuted = Color.rgb(71, 85, 105)

        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primaryColor }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(219, 234, 254)
            textSize = 10.5f
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when (result.input.jenisAsuransi) {
                JenisAsuransi.ALL_RISK -> Color.rgb(238, 242, 255)
                JenisAsuransi.TLO -> Color.rgb(254, 243, 199)
                JenisAsuransi.KOMBINASI -> Color.rgb(224, 242, 254)
            }
        }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when (result.input.jenisAsuransi) {
                JenisAsuransi.ALL_RISK -> Color.rgb(55, 48, 163)
                JenisAsuransi.TLO -> Color.rgb(146, 64, 14)
                JenisAsuransi.KOMBINASI -> Color.rgb(7, 89, 133)
            }
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Top banner
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 66f), 10f, 10f, headerBgPaint)
        canvas.drawText("HASIL SIMULASI KREDIT", margin + 18f, y + 28f, titlePaint)
        canvas.drawText(
            "${result.input.paket.label}  •  ${result.unitDisplay}",
            margin + 18f,
            y + 48f,
            subtitlePaint
        )
        val badgeText = when (result.input.jenisAsuransi) {
            JenisAsuransi.ALL_RISK -> "ALL RISK"
            JenisAsuransi.TLO -> "TLO"
            JenisAsuransi.KOMBINASI -> "KOMBINASI"
        }
        val badgeW = badgeTextPaint.measureText(badgeText) + 18f
        val badgeRect = RectF(pageWidth - margin - 16f - badgeW, y + 20f, pageWidth - margin - 16f, y + 42f)
        canvas.drawRoundRect(badgeRect, 11f, 11f, badgePaint)
        canvas.drawText(badgeText, badgeRect.left + 9f, badgeRect.top + 14.5f, badgeTextPaint)
        y += 84f

        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 10f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 10f
            textAlign = Paint.Align.RIGHT
        }
        val fadedValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(80, 71, 85, 105)
            textSize = 10f
            textAlign = Paint.Align.RIGHT
        }
        val boldValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val boldLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowBgPaint = Paint().apply { color = altBgColor }
        val linePaint = Paint().apply {
            color = borderColor
            strokeWidth = 0.8f
        }

        fun drawRow(label: String, value: String, index: Int, bold: Boolean = false, faded: Boolean = false) {
            val rowH = 22f
            if (index % 2 == 1) {
                canvas.drawRect(margin, y, pageWidth - margin, y + rowH, rowBgPaint)
            }
            canvas.drawLine(margin, y + rowH, pageWidth - margin, y + rowH, linePaint)
            canvas.drawText(label, margin + 10f, y + 14.5f, if (bold) boldLabelPaint else labelPaint)
            val chosenValuePaint = when {
                bold -> boldValuePaint
                faded -> fadedValuePaint
                else -> valuePaint
            }
            canvas.drawText(value, pageWidth - margin - 10f, y + 14.5f, chosenValuePaint)
            y += rowH
        }

        canvas.drawText("Hasil Simulasi", margin, y, sectionPaint)
        y += 10f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)

        data class PdfRow(val label: String, val value: String, val bold: Boolean = false, val faded: Boolean = false)
        val rows = listOf(
            PdfRow("Paket", result.input.paket.label),
            PdfRow("Unit", result.unitDisplay),
            PdfRow("Harga OTR", CreditCalculator.formatRupiah(result.otr)),
            PdfRow(
                "DP Murni",
                "${CreditCalculator.formatPercent(result.dpPersenAktual)}  |  ${CreditCalculator.formatRupiah(result.details.dpMurni)}"
            ),
            PdfRow("Tenor", "${result.tenorTahun} Tahun"),
            PdfRow("Jenis Asuransi", result.keteranganJenisAsuransi),
            PdfRow(
                result.asuransiLabelTabel,
                when {
                    result.isFreeInsurance && result.asuransiTampilNominal <= 0.0 -> "Gratis (Rp 0)"
                    result.isFreeInsurance -> "Gratis (+ ${CreditCalculator.formatRupiah(result.asuransiTampilNominal)})"
                    result.isFullAsuPH -> "Rp 0 (Masuk PH)"
                    else -> CreditCalculator.formatRupiah(result.asuransiTampilNominal)
                }
            ),
            PdfRow(
                "Provisi",
                if (result.input.provisiMasukPH) CreditCalculator.formatPercent(result.provisiPersen)
                else "${CreditCalculator.formatPercent(result.provisiPersen)}  |  ${CreditCalculator.formatRupiah(result.details.nominalProvisi)}",
                faded = result.input.provisiMasukPH
            ),
            PdfRow(
                "Admin",
                if (result.input.adminMasukPH) "Rp 0 (Masuk PH)" else CreditCalculator.formatRupiah(result.admin)
            ),
            PdfRow("Bunga Flat/Tahun", CreditCalculator.formatPercent(result.bungaTahunanPersen)),
            PdfRow(
                "Angsuran/Bulan",
                "${CreditCalculator.formatRupiah(result.angsuranBulat)} x ${result.tenorDisplayBulan} Bulan",
                bold = true
            ),
            PdfRow("TDP", CreditCalculator.formatRupiah(result.tdpBulat), bold = true)
        )
        rows.forEachIndexed { idx, row -> drawRow(row.label, row.value, idx, row.bold, row.faded) }

        y += 22f
        canvas.drawText("Rincian Pokok Hutang (PH) & Bunga", margin, y, sectionPaint)
        y += 10f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        val phRows = listOf(
            "Pokok Awal (OTR - DP Murni)" to CreditCalculator.formatRupiah(result.details.pokokAwal),
            "Biaya Kapitalisasi (Masuk PH)" to CreditCalculator.formatRupiah(result.details.biayaMasukPH),
            "Total Pokok Hutang (PH)" to CreditCalculator.formatRupiah(result.details.pokokHutang),
            "Total Bunga Flat" to CreditCalculator.formatRupiah(result.details.bungaFlatTotal),
            "Angsuran Murni" to CreditCalculator.formatRupiah(result.details.angsuranMurni)
        )
        phRows.forEachIndexed { idx, (l, v) -> drawRow(l, v, idx, idx == 2) }

        y += 22f
        canvas.drawText("Rincian Asuransi Berjalan", margin, y, sectionPaint)
        y += 10f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        result.rincianAsuransi.forEachIndexed { idx, item ->
            val riderSuffix = if (item.riderPremi > 0.0 && result.selectedRiders.isNotEmpty()) {
                " + ${result.selectedRiders.joinToString(" + ") { it.shortLabel }}"
            } else {
                ""
            }
            val label = if (result.isFreeInsurance && item.premi <= 0.0) {
                "Tahun ${item.tahunKe} (${item.tipeLabel})  •  Gratis (Smartcash)"
            } else if (result.isFreeInsurance) {
                "Tahun ${item.tahunKe} (${item.tipeLabel}$riderSuffix)  •  Base Gratis + Rider"
            } else {
                "Tahun ${item.tahunKe} (${item.tipeLabel}$riderSuffix)  •  Rate ${CreditCalculator.formatInsuranceRatePercent(item.totalRate * 100)}"
            }
            val valueText = if (result.isFreeInsurance && item.premi <= 0.0) {
                "Gratis (Rp 0)"
            } else {
                CreditCalculator.formatRupiah(item.premi)
            }
            drawRow(label, valueText, idx, false)
        }
        val totalInsPdfValue = if (result.isFreeInsurance && result.totalPremiAsuransi <= 0.0) {
            "Gratis (Rp 0)"
        } else {
            CreditCalculator.formatRupiah(result.totalPremiAsuransi)
        }
        drawRow("Total Premi Asuransi (diluar TJH/Lain Manual)", totalInsPdfValue, result.rincianAsuransi.size, true)

        y += 20f
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 9f
        }
        canvas.drawText(
            "Catatan: Perhitungan bersifat estimasi. Dokumen dibuat dari aplikasi Kalkulasi.",
            margin,
            y,
            footerPaint
        )
    }
}
