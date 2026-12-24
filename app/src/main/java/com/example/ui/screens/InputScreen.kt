package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.JenisAsuransi
import com.example.model.KategoriKendaraan
import com.example.model.MetodePerhitungan
import com.example.model.PaketKredit
import com.example.model.TjhOption
import com.example.model.Wilayah
import com.example.ui.CreditSimulationUiState
import com.example.ui.components.AppDropdownField
import com.example.ui.components.DecimalTextField
import com.example.ui.components.OptionCheckboxRow
import com.example.ui.components.RupiahTextField
import com.example.ui.components.SectionCard

private val TENOR_OPTIONS = listOf(12, 24, 36, 48, 60, 72, 84)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InputScreen(
    uiState: CreditSimulationUiState,
    onPaketChange: (PaketKredit) -> Unit,
    onWilayahChange: (Wilayah) -> Unit,
    onKategoriChange: (KategoriKendaraan) -> Unit,
    onNamaUnitChange: (String) -> Unit,
    onOtrChange: (String) -> Unit,
    onTenorChange: (Int) -> Unit,
    onJenisAsuransiChange: (JenisAsuransi) -> Unit,
    onBungaChange: (String) -> Unit,
    onProvisiChange: (String) -> Unit,
    onAdminChange: (String) -> Unit,
    onTjhChange: (TjhOption) -> Unit,
    onAsuransiLainChange: (String) -> Unit,
    onMetodeChange: (MetodePerhitungan) -> Unit,
    onDpPersenChange: (String) -> Unit,
    onTdpTargetChange: (String) -> Unit,
    onAngsuranTargetChange: (String) -> Unit,
    onAdminMasukPhChange: (Boolean) -> Unit,
    onProvisiMasukPhChange: (Boolean) -> Unit,
    onAsuransiMasukPhChange: (Boolean) -> Unit,
    onPakaiAddbChange: (Boolean) -> Unit,
    onCalculate: () -> Unit,
    onReset: () -> Unit,
    onOpenSettings: () -> Unit = {},
    contentWindowInsets: WindowInsets = WindowInsets.safeDrawing,
    applyBottomBarNavPadding: Boolean = true,
    modifier: Modifier = Modifier
) {
    val input = uiState.input

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = contentWindowInsets,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Simulasi Kredit",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Hitung angsuran & TDP kredit kendaraan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onReset,
                        modifier = Modifier.testTag("reset_form_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_reset),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Pengaturan & Info",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (applyBottomBarNavPadding) Modifier.navigationBarsPadding() else Modifier)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = onCalculate,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(vertical = 15.dp, horizontal = 24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .testTag("calculate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "HITUNG SIMULASI",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isWide = maxWidth >= 720.dp
            val maxContentWidth = if (isWide) 960.dp else 640.dp

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = maxContentWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            VehicleAndPackageSection(
                                input = input,
                                otrError = uiState.otrError,
                                onPaketChange = onPaketChange,
                                onWilayahChange = onWilayahChange,
                                onKategoriChange = onKategoriChange,
                                onNamaUnitChange = onNamaUnitChange,
                                onOtrChange = onOtrChange,
                                onTenorChange = onTenorChange,
                                onJenisAsuransiChange = onJenisAsuransiChange
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            FinancingTermsSection(
                                input = input,
                                targetError = uiState.targetError,
                                onBungaChange = onBungaChange,
                                onProvisiChange = onProvisiChange,
                                onAdminChange = onAdminChange,
                                onTjhChange = onTjhChange,
                                onAsuransiLainChange = onAsuransiLainChange,
                                onMetodeChange = onMetodeChange,
                                onDpPersenChange = onDpPersenChange,
                                onTdpTargetChange = onTdpTargetChange,
                                onAngsuranTargetChange = onAngsuranTargetChange
                            )
                        }
                    }
                } else {
                    VehicleAndPackageSection(
                        input = input,
                        otrError = uiState.otrError,
                        onPaketChange = onPaketChange,
                        onWilayahChange = onWilayahChange,
                        onKategoriChange = onKategoriChange,
                        onNamaUnitChange = onNamaUnitChange,
                        onOtrChange = onOtrChange,
                        onTenorChange = onTenorChange,
                        onJenisAsuransiChange = onJenisAsuransiChange
                    )

                    FinancingTermsSection(
                        input = input,
                        targetError = uiState.targetError,
                        onBungaChange = onBungaChange,
                        onProvisiChange = onProvisiChange,
                        onAdminChange = onAdminChange,
                        onTjhChange = onTjhChange,
                        onAsuransiLainChange = onAsuransiLainChange,
                        onMetodeChange = onMetodeChange,
                        onDpPersenChange = onDpPersenChange,
                        onTdpTargetChange = onTdpTargetChange,
                        onAngsuranTargetChange = onAngsuranTargetChange
                    )
                }

                // Pengaturan Biaya Masuk PH
                SectionCard(
                    title = "Pengaturan Biaya Masuk PH",
                    subtitle = "Atur komponen yang dikapitalisasi ke Pokok Hutang",
                    icon = Icons.Rounded.Tune
                ) {
                    if (input.isFullAsuPH) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Paket C (PC): seluruh premi asuransi, TJH & asuransi lain otomatis masuk Pokok Hutang.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    OptionCheckboxRow(
                        label = "Admin masuk Pokok Hutang",
                        checked = input.adminMasukPH,
                        enabled = input.isAdminPhEnabled,
                        helperText = if (input.isAdminPhEnabled) "Tersedia untuk Paket C" else "Hanya aktif pada Paket C",
                        onCheckedChange = onAdminMasukPhChange,
                        testTag = "checkbox_admin_ph"
                    )
                    OptionCheckboxRow(
                        label = "Provisi masuk Pokok Hutang",
                        checked = input.provisiMasukPH,
                        onCheckedChange = onProvisiMasukPhChange,
                        testTag = "checkbox_provisi_ph"
                    )
                    OptionCheckboxRow(
                        label = "Asuransi masuk Pokok Hutang",
                        checked = input.asuransiMasukPH,
                        helperText = if (input.isFullAsuPH) "Otomatis full semua tahun (Paket C PC)" else "Tahun 2 s/d akhir tenor masuk PH",
                        onCheckedChange = onAsuransiMasukPhChange,
                        testTag = "checkbox_asuransi_ph"
                    )
                    OptionCheckboxRow(
                        label = "ADDB (Angsuran Dibayar Di Belakang)",
                        checked = input.pakaiADDB,
                        enabled = input.isAddbEnabled,
                        helperText = if (input.isAddbEnabled) "Aktifkan bila angsuran ke-1 tidak masuk TDP" else "Nonaktif untuk Smartcash 12 bulan",
                        onCheckedChange = onPakaiAddbChange,
                        testTag = "checkbox_addb"
                    )
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun VehicleAndPackageSection(
    input: com.example.model.CreditSimulationInput,
    otrError: String?,
    onPaketChange: (PaketKredit) -> Unit,
    onWilayahChange: (Wilayah) -> Unit,
    onKategoriChange: (KategoriKendaraan) -> Unit,
    onNamaUnitChange: (String) -> Unit,
    onOtrChange: (String) -> Unit,
    onTenorChange: (Int) -> Unit,
    onJenisAsuransiChange: (JenisAsuransi) -> Unit
) {
    SectionCard(
        title = "Paket & Kendaraan",
        subtitle = "Data unit, wilayah, dan tenor kredit",
        icon = Icons.Rounded.DirectionsCar
    ) {
        AppDropdownField(
            label = "Paket Kredit",
            selectedValue = input.paket,
            options = PaketKredit.entries,
            optionLabel = { it.label },
            onOptionSelected = onPaketChange,
            testTag = "dropdown_paket"
        )

        AppDropdownField(
            label = "Wilayah",
            selectedValue = input.wilayah,
            options = Wilayah.entries,
            optionLabel = { it.label },
            onOptionSelected = onWilayahChange,
            testTag = "dropdown_wilayah"
        )

        AppDropdownField(
            label = "Kategori Kendaraan",
            selectedValue = input.kategori,
            options = KategoriKendaraan.entries,
            optionLabel = { it.label },
            onOptionSelected = onKategoriChange,
            testTag = "dropdown_kategori"
        )

        OutlinedTextField(
            value = input.namaUnit,
            onValueChange = onNamaUnitChange,
            label = { Text("Nama Unit (Opsional)") },
            placeholder = { Text("Contoh: Pajero Sport") },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedLabelColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_nama_unit")
        )

        RupiahTextField(
            label = "Harga OTR",
            value = input.otrText,
            onValueChange = onOtrChange,
            placeholder = "Masukkan Harga",
            errorText = otrError,
            testTag = "input_otr"
        )

        AppDropdownField(
            label = "Tenor",
            selectedValue = input.tenorBulan,
            options = TENOR_OPTIONS,
            optionLabel = { "$it Bulan (${it / 12} Tahun)" },
            onOptionSelected = onTenorChange,
            testTag = "dropdown_tenor"
        )

        AppDropdownField(
            label = "Jenis Asuransi",
            selectedValue = input.jenisAsuransi,
            options = JenisAsuransi.entries,
            optionLabel = { it.label },
            onOptionSelected = onJenisAsuransiChange,
            testTag = "dropdown_asuransi"
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FinancingTermsSection(
    input: com.example.model.CreditSimulationInput,
    targetError: String?,
    onBungaChange: (String) -> Unit,
    onProvisiChange: (String) -> Unit,
    onAdminChange: (String) -> Unit,
    onTjhChange: (TjhOption) -> Unit,
    onAsuransiLainChange: (String) -> Unit,
    onMetodeChange: (MetodePerhitungan) -> Unit,
    onDpPersenChange: (String) -> Unit,
    onTdpTargetChange: (String) -> Unit,
    onAngsuranTargetChange: (String) -> Unit
) {
    SectionCard(
        title = "Pembiayaan & Opsi Hitung",
        subtitle = "Bunga, biaya tambahan, dan target perhitungan",
        icon = Icons.Rounded.Payments
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DecimalTextField(
                label = "Bunga",
                value = input.bungaText,
                onValueChange = onBungaChange,
                placeholder = "3.5",
                modifier = Modifier.weight(1f),
                testTag = "input_bunga"
            )
            DecimalTextField(
                label = "Provisi",
                value = input.provisiText,
                onValueChange = onProvisiChange,
                placeholder = "1.5",
                modifier = Modifier.weight(1f),
                testTag = "input_provisi"
            )
        }

        RupiahTextField(
            label = "Biaya Admin",
            value = input.adminText,
            onValueChange = onAdminChange,
            testTag = "input_admin"
        )

        AppDropdownField(
            label = "TJH (Tanggung Jawab Hukum)",
            selectedValue = input.tjhOption,
            options = TjhOption.entries,
            optionLabel = { it.label },
            onOptionSelected = onTjhChange,
            testTag = "dropdown_tjh"
        )

        RupiahTextField(
            label = "Asuransi Lain (per Tahun)",
            value = input.asuransiLainText,
            onValueChange = onAsuransiLainChange,
            testTag = "input_asuransi_lain"
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Opsi Perhitungan",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                MetodePerhitungan.entries.forEachIndexed { index, metode ->
                    SegmentedButton(
                        selected = input.metode == metode,
                        onClick = { onMetodeChange(metode) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = MetodePerhitungan.entries.size
                        ),
                        modifier = Modifier.testTag("metode_${metode.name.lowercase()}")
                    ) {
                        Text(
                            text = metode.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        when (input.metode) {
            MetodePerhitungan.PERSEN -> DecimalTextField(
                label = "DP (%)",
                value = input.dpPersenText,
                onValueChange = onDpPersenChange,
                placeholder = "20",
                testTag = "input_dp_persen"
            )
            MetodePerhitungan.TDP -> RupiahTextField(
                label = "Target TDP (Rp)",
                value = input.tdpTargetText,
                onValueChange = onTdpTargetChange,
                placeholder = "Masukkan target TDP",
                errorText = targetError,
                testTag = "input_tdp_target"
            )
            MetodePerhitungan.ANGSURAN -> RupiahTextField(
                label = "Target Angsuran (Rp)",
                value = input.angsuranTargetText,
                onValueChange = onAngsuranTargetChange,
                placeholder = "Masukkan target angsuran",
                errorText = targetError,
                testTag = "input_angsuran_target"
            )
        }
    }
}
