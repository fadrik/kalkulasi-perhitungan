package com.example.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferences
import com.example.domain.CreditCalculator
import com.example.model.CreditSimulationInput
import com.example.model.CreditSimulationResult
import com.example.model.InsuranceRider
import com.example.model.JenisAsuransi
import com.example.model.KategoriKendaraan
import com.example.model.MAX_CREDIT_TENOR_YEARS
import com.example.model.MAX_INSURANCE_RIDERS
import com.example.model.MetodePerhitungan
import com.example.model.PaketKredit
import com.example.model.TjhOption
import com.example.model.Wilayah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    INPUT,
    RESULT
}

@Immutable
data class CreditSimulationUiState(
    val input: CreditSimulationInput = CreditSimulationInput(),
    val currentScreen: AppScreen = AppScreen.INPUT,
    val result: CreditSimulationResult? = null,
    val tenorResults: Map<Int, CreditSimulationResult> = emptyMap(),
    val selectedResultTenorYear: Int? = null,
    val errorMessage: String? = null,
    val otrError: String? = null,
    val targetError: String? = null
) {
    val activeResult: CreditSimulationResult?
        get() = selectedResultTenorYear?.let { tenorResults[it] } ?: result
}

class CreditSimulationViewModel(
    private val prefs: AppPreferences? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CreditSimulationUiState(
            input = prefs?.loadCreditInput() ?: CreditSimulationInput()
        )
    )
    val uiState: StateFlow<CreditSimulationUiState> = _uiState.asStateFlow()

    private var persistJob: Job? = null
    private var hasPendingSave = false

    private fun schedulePersist(input: CreditSimulationInput) {
        if (prefs == null) return
        hasPendingSave = true
        persistJob?.cancel()
        persistJob = viewModelScope.launch(Dispatchers.IO) {
            delay(250)
            prefs.saveCreditInput(input)
            hasPendingSave = false
        }
    }

    private fun updateAndPersist(transform: (CreditSimulationUiState) -> CreditSimulationUiState) {
        var latestInput: CreditSimulationInput? = null
        _uiState.update { state ->
            val updated = transform(state)
            latestInput = updated.input
            updated
        }
        latestInput?.let(::schedulePersist)
    }

    override fun onCleared() {
        persistJob?.cancel()
        if (hasPendingSave) {
            prefs?.saveCreditInput(_uiState.value.input)
            hasPendingSave = false
        }
        super.onCleared()
    }

    fun onPaketChange(paket: PaketKredit) {
        updateAndPersist { state ->
            val isSmartcash = paket == PaketKredit.SMARTCASH
            val updatedAdminPH = if (paket == PaketKredit.PAKET_C) state.input.adminMasukPH else false
            val updatedAsuPH = if (isSmartcash) false else state.input.asuransiMasukPH
            val updatedTenor = if (isSmartcash) 12 else state.input.tenorBulan
            val updatedADDB = if (isSmartcash) false else state.input.pakaiADDB
            val updatedJenis = if (isSmartcash && state.input.jenisAsuransi == JenisAsuransi.KOMBINASI) {
                JenisAsuransi.ALL_RISK
            } else {
                state.input.jenisAsuransi
            }
            val targetYear = (updatedTenor / 12).coerceIn(1, MAX_CREDIT_TENOR_YEARS)
            state.copy(
                input = state.input.copy(
                    paket = paket,
                    adminMasukPH = updatedAdminPH,
                    asuransiMasukPH = updatedAsuPH,
                    tenorBulan = updatedTenor,
                    jenisAsuransi = updatedJenis,
                    pakaiADDB = updatedADDB,
                    bungaText = if (isSmartcash) "0" else state.input.bungaForYear(targetYear),
                    provisiText = state.input.provisiForYear(targetYear)
                ),
                errorMessage = null
            )
        }
    }

    fun onWilayahChange(wilayah: Wilayah) {
        updateAndPersist { it.copy(input = it.input.copy(wilayah = wilayah), errorMessage = null) }
    }

    fun onKategoriChange(kategori: KategoriKendaraan) {
        updateAndPersist { it.copy(input = it.input.copy(kategori = kategori), errorMessage = null) }
    }

    fun onNamaUnitChange(value: String) {
        updateAndPersist { it.copy(input = it.input.copy(namaUnit = value), errorMessage = null) }
    }

    fun onOtrChange(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }
        updateAndPersist {
            it.copy(
                input = it.input.copy(otrText = digitsOnly),
                otrError = null,
                errorMessage = null
            )
        }
    }

    fun onTenorChange(tenorBulan: Int) {
        updateAndPersist { state ->
            val effectiveTenor = if (state.input.isSmartcash) 12 else tenorBulan
            val disableAddb = state.input.isSmartcash && effectiveTenor == 12
            val targetYear = (effectiveTenor / 12).coerceIn(1, MAX_CREDIT_TENOR_YEARS)
            state.copy(
                input = state.input.copy(
                    tenorBulan = effectiveTenor,
                    pakaiADDB = if (disableAddb) false else state.input.pakaiADDB,
                    bungaText = if (state.input.isSmartcash) "0" else state.input.bungaForYear(targetYear),
                    provisiText = state.input.provisiForYear(targetYear)
                ),
                errorMessage = null
            )
        }
    }

    fun onJenisAsuransiChange(jenis: JenisAsuransi) {
        updateAndPersist { state ->
            val effectiveJenis = if (state.input.isSmartcash && jenis == JenisAsuransi.KOMBINASI) {
                JenisAsuransi.ALL_RISK
            } else {
                jenis
            }
            state.copy(input = state.input.copy(jenisAsuransi = effectiveJenis), errorMessage = null)
        }
    }

    fun onBungaForYearChange(year: Int, raw: String) {
        val safeYear = year.coerceIn(1, MAX_CREDIT_TENOR_YEARS)
        val sanitized = sanitizeDecimalInput(raw)
        updateAndPersist { state ->
            if (state.input.isSmartcash) return@updateAndPersist state
            val existing = state.input.bungaPerTenor
            val baseMap = if (existing.isEmpty() && state.input.bungaText.isNotBlank() && state.input.bungaText != "0") {
                (1..MAX_CREDIT_TENOR_YEARS).associateWith { state.input.bungaText }.toMutableMap()
            } else {
                existing.toMutableMap()
            }
            baseMap[safeYear] = sanitized
            val activeText = baseMap[state.input.tenorTahun] ?: "0"
            state.copy(
                input = state.input.copy(
                    bungaPerTenor = baseMap,
                    bungaText = activeText
                ),
                errorMessage = null
            )
        }
    }

    fun onProvisiForYearChange(year: Int, raw: String) {
        val safeYear = year.coerceIn(1, MAX_CREDIT_TENOR_YEARS)
        val sanitized = sanitizeDecimalInput(raw)
        updateAndPersist { state ->
            val existing = state.input.provisiPerTenor
            val baseMap = if (existing.isEmpty() && state.input.provisiText.isNotBlank() && state.input.provisiText != "0") {
                (1..MAX_CREDIT_TENOR_YEARS).associateWith { state.input.provisiText }.toMutableMap()
            } else {
                existing.toMutableMap()
            }
            baseMap[safeYear] = sanitized
            val activeText = baseMap[state.input.tenorTahun] ?: "0"
            state.copy(
                input = state.input.copy(
                    provisiPerTenor = baseMap,
                    provisiText = activeText
                ),
                errorMessage = null
            )
        }
    }

    fun onBungaChange(raw: String) {
        onBungaForYearChange(_uiState.value.input.tenorTahun, raw)
    }

    fun onProvisiChange(raw: String) {
        onProvisiForYearChange(_uiState.value.input.tenorTahun, raw)
    }

    fun onAdminChange(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }
        updateAndPersist { it.copy(input = it.input.copy(adminText = digitsOnly), errorMessage = null) }
    }

    fun onTjhChange(option: TjhOption) {
        updateAndPersist { it.copy(input = it.input.copy(tjhOption = option), errorMessage = null) }
    }

    fun onToggleRider(rider: InsuranceRider) {
        updateAndPersist { state ->
            val current = state.input.selectedRiders
            val next = if (rider in current) {
                current - rider
            } else if (current.size < MAX_INSURANCE_RIDERS) {
                current + rider
            } else {
                current
            }
            state.copy(input = state.input.copy(selectedRiders = next), errorMessage = null)
        }
    }

    fun onClearRiders() {
        updateAndPersist { it.copy(input = it.input.copy(selectedRiders = emptySet()), errorMessage = null) }
    }

    fun onAsuransiLainChange(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }
        updateAndPersist {
            it.copy(input = it.input.copy(asuransiLainText = digitsOnly), errorMessage = null)
        }
    }

    fun onMetodeChange(metode: MetodePerhitungan) {
        updateAndPersist {
            it.copy(
                input = it.input.copy(metode = metode),
                targetError = null,
                errorMessage = null
            )
        }
    }

    fun onDpPersenChange(raw: String) {
        val sanitized = sanitizeDecimalInput(raw)
        updateAndPersist {
            it.copy(
                input = it.input.copy(dpPersenText = sanitized),
                targetError = null,
                errorMessage = null
            )
        }
    }

    fun onTdpTargetChange(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }
        updateAndPersist {
            it.copy(
                input = it.input.copy(tdpTargetText = digitsOnly),
                targetError = null,
                errorMessage = null
            )
        }
    }

    fun onAngsuranTargetChange(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }
        updateAndPersist {
            it.copy(
                input = it.input.copy(angsuranTargetText = digitsOnly),
                targetError = null,
                errorMessage = null
            )
        }
    }

    fun onAdminMasukPhChange(checked: Boolean) {
        updateAndPersist { state ->
            if (!state.input.isAdminPhEnabled) state
            else state.copy(input = state.input.copy(adminMasukPH = checked))
        }
    }

    fun onProvisiMasukPhChange(checked: Boolean) {
        updateAndPersist { it.copy(input = it.input.copy(provisiMasukPH = checked)) }
    }

    fun onAsuransiMasukPhChange(checked: Boolean) {
        updateAndPersist { state ->
            if (!state.input.isAsuPhEnabled) state
            else state.copy(input = state.input.copy(asuransiMasukPH = checked))
        }
    }

    fun onPakaiAddbChange(checked: Boolean) {
        updateAndPersist { state ->
            if (!state.input.isAddbEnabled) state
            else state.copy(input = state.input.copy(pakaiADDB = checked))
        }
    }

    fun onCalculate() {
        val current = _uiState.value.input
        val otrVal = CreditCalculator.parseRupiah(current.otrText)
        if (otrVal <= 0.0) {
            _uiState.update {
                it.copy(
                    otrError = "Masukkan Harga OTR terlebih dahulu",
                    errorMessage = "Harga OTR wajib diisi lebih dari 0."
                )
            }
            return
        }
        if (current.metode == MetodePerhitungan.TDP && CreditCalculator.parseRupiah(current.tdpTargetText) <= 0.0) {
            _uiState.update {
                it.copy(
                    targetError = "Masukkan target TDP",
                    errorMessage = "Target TDP wajib diisi lebih dari 0."
                )
            }
            return
        }
        if (current.metode == MetodePerhitungan.ANGSURAN && CreditCalculator.parseRupiah(current.angsuranTargetText) <= 0.0) {
            _uiState.update {
                it.copy(
                    targetError = "Masukkan target Angsuran",
                    errorMessage = "Target Angsuran wajib diisi lebih dari 0."
                )
            }
            return
        }

        persistJob?.cancel()
        hasPendingSave = false
        prefs?.saveCreditInput(current)

        CreditCalculator.calculateAllTenors(current)
            .onSuccess { results ->
                val primary = results[current.tenorTahun] ?: results.values.last()
                _uiState.update {
                    it.copy(
                        result = primary,
                        tenorResults = results,
                        selectedResultTenorYear = primary.tenorTahun,
                        currentScreen = AppScreen.RESULT,
                        otrError = null,
                        targetError = null,
                        errorMessage = null
                    )
                }
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message ?: "Gagal menghitung simulasi.") }
            }
    }

    fun onSelectResultTenorYear(year: Int) {
        _uiState.update { state ->
            val chosen = state.tenorResults[year] ?: return@update state
            state.copy(
                selectedResultTenorYear = year,
                result = chosen
            )
        }
    }

    fun onBackToInput() {
        _uiState.update { it.copy(currentScreen = AppScreen.INPUT, errorMessage = null) }
    }

    fun onResetForm() {
        persistJob?.cancel()
        hasPendingSave = false
        prefs?.clearCreditInput()
        _uiState.value = CreditSimulationUiState()
    }

    fun loadSavedInput(input: CreditSimulationInput) {
        persistJob?.cancel()
        hasPendingSave = false
        prefs?.saveCreditInput(input)
        val calculated = CreditCalculator.calculateAllTenors(input).getOrNull()
        val primary = calculated?.let { results ->
            results[input.tenorTahun] ?: results.values.lastOrNull()
        }
        _uiState.update { state ->
            state.copy(
                input = input,
                result = primary,
                tenorResults = calculated ?: emptyMap(),
                selectedResultTenorYear = primary?.tenorTahun,
                currentScreen = if (primary != null) AppScreen.RESULT else AppScreen.INPUT,
                otrError = null,
                targetError = null,
                errorMessage = null
            )
        }
    }

    fun applyAiCalculation(
        input: CreditSimulationInput,
        result: CreditSimulationResult,
        openResultScreen: Boolean = false
    ) {
        prefs?.saveCreditInput(input)
        val allResults = CreditCalculator.calculateAllTenors(input)
            .getOrElse { emptyMap() } + (result.tenorTahun to result)
        _uiState.update { state ->
            state.copy(
                input = input,
                result = result,
                tenorResults = allResults,
                selectedResultTenorYear = result.tenorTahun,
                currentScreen = if (openResultScreen) AppScreen.RESULT else state.currentScreen,
                otrError = null,
                targetError = null,
                errorMessage = null
            )
        }
    }

    fun openResultScreen() {
        _uiState.update { state ->
            if (state.activeResult != null) state.copy(currentScreen = AppScreen.RESULT) else state
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun sanitizeDecimalInput(raw: String): String {
        val normalized = raw.replace(',', '.')
        val builder = StringBuilder()
        var dotSeen = false
        for (ch in normalized) {
            if (ch.isDigit()) {
                builder.append(ch)
            } else if (ch == '.' && !dotSeen) {
                if (builder.isEmpty()) builder.append('0')
                builder.append('.')
                dotSeen = true
            }
        }
        return builder.toString()
    }

    class Factory(private val prefs: AppPreferences) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CreditSimulationViewModel(prefs) as T
        }
    }
}
