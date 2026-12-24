package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CreditCalculator
import com.example.domain.InsuranceProjectionCalculator
import com.example.domain.InsuranceYearProjection
import com.example.model.JenisAsuransi
import com.example.model.KategoriKendaraan
import com.example.model.Wilayah
import com.example.ui.InsuranceProjectionUiState
import com.example.ui.components.AppDropdownField
import com.example.ui.components.InsuranceTypeBadge
import com.example.ui.components.RupiahTextField
import com.example.ui.components.SectionCard
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AmberTlo

private val TENOR_YEARS = (1..8).toList()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsuranceProjectionScreen(
    uiState: InsuranceProjectionUiState,
    onKategoriChange: (KategoriKendaraan) -> Unit,
    onWilayahChange: (Wilayah) -> Unit,
    onOtrChange: (String) -> Unit,
    onTjhChange: (String) -> Unit,
    onTenorChange: (Int) -> Unit,
    onCalculate: () -> Unit,
    onReset: () -> Unit,
    onOpenSettings: () -> Unit = {},
    contentWindowInsets: WindowInsets = WindowInsets.statusBars,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val input = uiState.input
    val result = uiState.result

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = contentWindowInsets,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Asuransi Pro",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Proyeksi detail wilayah & tenor 8 tahun",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (result != null) {
                        IconButton(
                            onClick = {
                                val text = InsuranceProjectionCalculator.buildShareText(result)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_SUBJECT, "Proyeksi Asuransi ${result.tenorTahun} Tahun")
                                    putExtra(Intent.EXTRA_TEXT, text)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Bagikan Proyeksi Asuransi"))
                            },
                            modifier = Modifier.testTag("insurance_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.cd_share),
                                tint = AccentCyan
                            )
                        }
                    }
                    IconButton(
                        onClick = onReset,
                        modifier = Modifier.testTag("insurance_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_reset),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("insurance_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Pengaturan & Info",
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionCard(
                    title = "Parameter Proyeksi",
                    subtitle = "Bandingkan tarif All Risk vs TLO hingga 8 tahun",
                    icon = Icons.Rounded.Shield
                ) {
                    AppDropdownField(
                        label = "Jenis Kendaraan",
                        selectedValue = input.kategori,
                        options = KategoriKendaraan.entries,
                        optionLabel = { it.label },
                        onOptionSelected = onKategoriChange,
                        testTag = "ins_dropdown_kategori"
                    )

                    AppDropdownField(
                        label = "Wilayah",
                        selectedValue = input.wilayah,
                        options = Wilayah.entries,
                        optionLabel = { it.label },
                        onOptionSelected = onWilayahChange,
                        testTag = "ins_dropdown_wilayah"
                    )

                    RupiahTextField(
                        label = "Harga OTR",
                        value = input.otrText,
                        onValueChange = onOtrChange,
                        placeholder = "Contoh: 250.000.000",
                        errorText = uiState.otrError,
                        testTag = "ins_input_otr"
                    )

                    RupiahTextField(
                        label = "TJH Pihak ke-3",
                        value = input.tjhText,
                        onValueChange = onTjhChange,
                        placeholder = "Contoh: 10.000.000",
                        testTag = "ins_input_tjh"
                    )

                    AppDropdownField(
                        label = "Tenor",
                        selectedValue = input.tenorTahun,
                        options = TENOR_YEARS,
                        optionLabel = { "$it Tahun" },
                        onOptionSelected = onTenorChange,
                        testTag = "ins_dropdown_tenor"
                    )

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = onCalculate,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ins_calculate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "HITUNG PROYEKSI",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                AnimatedVisibility(
                    visible = result != null,
                    enter = fadeIn() + slideInVertically { it / 6 }
                ) {
                    if (result != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Dual Total Cards
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val accent = com.example.ui.theme.LocalAccentColor.current
                                TotalProjectionCard(
                                    label = "Total All Risk (${result.tenorTahun} Thn)",
                                    value = CreditCalculator.formatRupiah(result.totalAllRisk),
                                    colors = listOf(accent.primaryLight, accent.primaryLightEnd),
                                    modifier = Modifier.weight(1f)
                                )
                                TotalProjectionCard(
                                    label = "Total TLO (${result.tenorTahun} Thn)",
                                    value = CreditCalculator.formatRupiah(result.totalTlo),
                                    colors = listOf(AmberTlo, Color(0xFFB45309)),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Yearly cards
                            result.years.forEach { yearItem ->
                                YearProjectionCard(item = yearItem, hasTjh = result.tjhNominal > 0.0)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TotalProjectionCard(
    label: String,
    value: String,
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(colors = colors))
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun YearProjectionCard(
    item: InsuranceYearProjection,
    hasTjh: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tahun ke-${item.tahunKe}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = "Pertanggungan ${item.nilaiPertanggunganPersen}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            ProjectionDataRow("Harga Pasar Unit", CreditCalculator.formatRupiah(item.hargaPasarUnit))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InsuranceTypeBadge(jenis = JenisAsuransi.ALL_RISK, label = "ALL RISK")
                    Text(
                        text = if (hasTjh) "(+TJH) ${CreditCalculator.formatPercent(item.rateAllRisk * 100)}"
                        else CreditCalculator.formatPercent(item.rateAllRisk * 100),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = CreditCalculator.formatRupiah(item.premiAllRisk),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InsuranceTypeBadge(jenis = JenisAsuransi.TLO, label = "TLO")
                    Text(
                        text = if (hasTjh) "(+TJH) ${CreditCalculator.formatPercent(item.rateTlo * 100)}"
                        else CreditCalculator.formatPercent(item.rateTlo * 100),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = CreditCalculator.formatRupiah(item.premiTlo),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProjectionDataRow(
                label = "Selisih Premi",
                value = CreditCalculator.formatRupiah(item.selisihPremi),
                highlight = true
            )
        }
    }
}

@Composable
private fun ProjectionDataRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
