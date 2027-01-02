package com.example.ui.components

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AmortizationCalculator
import com.example.domain.AmortizationPdfExporter
import com.example.domain.AmortizationRow
import com.example.domain.CreditCalculator
import com.example.model.CreditSimulationResult
import com.example.ui.i18n.appStrings
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.NumberFormat
import java.util.Locale

private val COL_MONTH = 62.dp
private val COL_INSTALLMENT = 112.dp
private val COL_PRINCIPAL = 112.dp
private val COL_INTEREST = 104.dp
private val COL_BALANCE = 122.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmortizationScheduleSheet(
    result: CreditSimulationResult,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val s = appStrings()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val schedule = remember(result) { AmortizationCalculator.buildFlatSchedule(result) }
    val horizontalScrollState = rememberScrollState()
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID")) }
    val scope = rememberCoroutineScope()
    var previewPdfFile by remember { mutableStateOf<File?>(null) }
    var isGeneratingPreview by remember { mutableStateOf(false) }
    var isGeneratingExport by remember { mutableStateOf(false) }
    val isEnglish = s.code == "en"

    fun shareSchedule() {
        val text = AmortizationCalculator.formatShareText(
            schedule = schedule,
            unitDisplay = result.unitDisplay,
            flatRatePercent = result.bungaTahunanPersen,
            isEnglish = isEnglish
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, "${s.amortShareSubject} - ${result.unitDisplay}")
            putExtra(Intent.EXTRA_TEXT, text)
            type = "text/plain"
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, s.amortShareChooser))
        }
    }

    fun generateAndPreviewPdf() {
        if (isGeneratingPreview || isGeneratingExport) return
        isGeneratingPreview = true
        scope.launch {
            val fileResult = runCatching {
                withContext(Dispatchers.IO) {
                    AmortizationPdfExporter.generatePdfFile(
                        context = context,
                        result = result,
                        schedule = schedule,
                        isEnglish = isEnglish
                    )
                }
            }
            isGeneratingPreview = false
            fileResult
                .onSuccess { previewPdfFile = it }
                .onFailure {
                    Toast.makeText(context, s.amortPdfExportFailed, Toast.LENGTH_SHORT).show()
                }
        }
    }

    fun generateAndSharePdf() {
        if (isGeneratingPreview || isGeneratingExport) return
        isGeneratingExport = true
        scope.launch {
            val fileResult = runCatching {
                withContext(Dispatchers.IO) {
                    AmortizationPdfExporter.generatePdfFile(
                        context = context,
                        result = result,
                        schedule = schedule,
                        isEnglish = isEnglish
                    )
                }
            }
            isGeneratingExport = false
            fileResult
                .onSuccess { file ->
                    AmortizationPdfExporter.sharePdfFile(
                        context = context,
                        pdfFile = file,
                        title = s.amortPdfDocTitle(result.unitDisplay),
                        isEnglish = isEnglish
                    )
                }
                .onFailure {
                    Toast.makeText(context, s.amortPdfExportFailed, Toast.LENGTH_SHORT).show()
                }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(38.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TableChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.amortTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = s.amortSubtitle(schedule.tenorMonths, result.skemaPembayaranSingkat),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { shareSchedule() },
                    modifier = Modifier.testTag("amort_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = s.share,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("amort_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = s.close,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Summary strip
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStat(
                        label = s.amortPrincipalLabel,
                        value = CreditCalculator.formatRupiah(schedule.totalPrincipal),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStat(
                        label = s.amortTotalInterestLabel,
                        value = CreditCalculator.formatRupiah(schedule.totalInterest),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStat(
                        label = s.amortTotalPaymentLabel,
                        value = CreditCalculator.formatRupiah(schedule.totalPayment),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Subtle context notes for ADDM or installment rounding
            if (!schedule.isAddb || schedule.hasRoundingDifference) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(16.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (!schedule.isAddb) {
                                Text(
                                    text = s.amortAddmNote(schedule.activeMonthlyPayments),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (schedule.hasRoundingDifference) {
                                Text(
                                    text = s.amortRoundingNote(
                                        CreditCalculator.formatRupiah(schedule.monthlyRoundedInstallment)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Scrollable Amortization Table
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("amort_table_container")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(horizontalScrollState)
                ) {
                    // Header row
                    Row(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeaderCell(s.amortColMonth, COL_MONTH, TextAlign.Start)
                        HeaderCell(s.amortColInstallment, COL_INSTALLMENT, TextAlign.End)
                        HeaderCell(s.amortColPrincipal, COL_PRINCIPAL, TextAlign.End)
                        HeaderCell(s.amortColInterest, COL_INTEREST, TextAlign.End)
                        HeaderCell(s.amortColBalance, COL_BALANCE, TextAlign.End)
                    }

                    // Body rows
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 360.dp)
                    ) {
                        itemsIndexed(schedule.rows, key = { _, row -> row.key }) { index, row ->
                            AmortizationRowItem(
                                row = row,
                                numberFmt = numberFmt,
                                paidOffLabel = s.amortPaidOffLabel,
                                zebra = index % 2 == 1
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        }
                    }

                    // Totals footer row
                    Row(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.amortTotalRowLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.width(COL_MONTH)
                        )
                        TotalCell(numberFmt.format(schedule.totalPayment), COL_INSTALLMENT)
                        TotalCell(numberFmt.format(schedule.totalPrincipal), COL_PRINCIPAL)
                        TotalCell(numberFmt.format(schedule.totalInterest), COL_INTEREST)
                        TotalCell("0", COL_BALANCE)
                    }
                }
            }

            // PDF Preview & Export actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { generateAndPreviewPdf() },
                    enabled = !isGeneratingPreview && !isGeneratingExport,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("amort_view_pdf_button")
                ) {
                    if (isGeneratingPreview) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = s.amortViewPdfBtn,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = { generateAndSharePdf() },
                    enabled = !isGeneratingPreview && !isGeneratingExport,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("amort_export_pdf_button")
                ) {
                    if (isGeneratingExport) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = s.amortExportPdfBtn,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(2.dp))
        }
    }

    previewPdfFile?.let { file ->
        PdfViewerDialog(
            initialSource = PdfSource.LocalFile(
                file = file,
                title = s.amortPdfDocTitle(result.unitDisplay)
            ),
            onDismiss = { previewPdfFile = null },
            onPrint = {
                AmortizationPdfExporter.printOrSavePdf(
                    context = context,
                    result = result,
                    schedule = schedule,
                    isEnglish = isEnglish
                )
            },
            onShareFile = { pdf ->
                AmortizationPdfExporter.sharePdfFile(
                    context = context,
                    pdfFile = pdf,
                    title = s.amortPdfDocTitle(result.unitDisplay),
                    isEnglish = isEnglish
                )
            }
        )
    }
}

@Composable
private fun SummaryStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HeaderCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    align: TextAlign
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimary,
        textAlign = align,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 4.dp)
    )
}

@Composable
private fun AmortizationRowItem(
    row: AmortizationRow,
    numberFmt: NumberFormat,
    paidOffLabel: String,
    zebra: Boolean
) {
    val bg = when {
        row.includedInTdp -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.48f)
        row.isPaidOffEmpty -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.28f)
        zebra -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.surface
    }
    Row(
        modifier = Modifier
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .width(COL_MONTH)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (row.includedInTdp) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = "TDP",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            } else {
                Text(
                    text = row.month.toString(),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (row.isPaidOffEmpty) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        if (row.isPaidOffEmpty) {
            NumberCell("-", COL_INSTALLMENT, muted = true)
            NumberCell("-", COL_PRINCIPAL, muted = true)
            NumberCell("-", COL_INTEREST, muted = true)
            Row(
                modifier = Modifier
                    .width(COL_BALANCE)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = paidOffLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        } else {
            NumberCell(numberFmt.format(row.installment), COL_INSTALLMENT, bold = true)
            NumberCell(numberFmt.format(row.principal), COL_PRINCIPAL)
            NumberCell(numberFmt.format(row.interest), COL_INTEREST)
            NumberCell(numberFmt.format(row.remainingPrincipal), COL_BALANCE)
        }
    }
}

@Composable
private fun NumberCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    bold: Boolean = false,
    muted: Boolean = false
) {
    Text(
        text = text,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 12.sp,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.End,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 4.dp)
    )
}

@Composable
private fun TotalCell(
    text: String,
    width: androidx.compose.ui.unit.Dp
) {
    Text(
        text = text,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        textAlign = TextAlign.End,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 4.dp)
    )
}
