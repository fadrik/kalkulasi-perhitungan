package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppPreferences
import com.example.domain.CreditCalculator
import com.example.model.CreditSimulationInput
import com.example.model.CreditSimulationResult
import com.example.model.InsuranceRider
import com.example.model.JenisAsuransi
import com.example.model.KategoriKendaraan
import com.example.model.MAX_INSURANCE_RIDERS
import com.example.model.MetodePerhitungan
import com.example.model.PaketKredit
import com.example.model.TjhOption
import com.example.model.Wilayah
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppScreen {
    INPUT,
    RESULT
}

data class CreditSimulationUiState(
    val input: CreditSimulationInput = CreditSimulationInput(),
    val currentScreen: AppScreen = AppScreen.INPUT,
    val result: CreditSimulationResult? = null,
    val errorMessage: String? = null,
    val otrError: String? = null,
    val targetError: String? = null
)

class CreditSimulationViewModel(
    private val prefs: AppPreferences? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CreditSimulationUiState(
            input = prefs?.loadCreditInput() ?: CreditSimulationInput()
        )
    )
    val uiState: StateFlow<CreditSimulationUiState> = _uiState.asStateFlow()

    private fun updateAndPersist(transform: (CreditSimulationUiState) -> CreditSimulationUiState) {
        _uiState.update { state ->
            val updated = transform(state)
            prefs?.saveCreditInput(updated.input)
            updated
        }
    }

    fun onPaketChange(paket: PaketKredit) {
        updateAndPersist { state ->
            val updatedAdminPH = if (paket == PaketKredit.PAKET_C) state.input.adminMasukPH else false
            val updatedTenor = if (paket == PaketKredit.SMARTCASH) 12 else state.input.tenorBulan
            val updatedADDB = if (paket == PaketKredit.SMARTCASH) false else state.input.pakaiADDB
            state.copy(
                input = state.input.copy(
                    paket = paket,
                    adminMasukPH = updatedAdminPH,
                    tenorBulan = updatedTenor,
                    pakaiADDB = updatedADDB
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
            val disableAddb = state.input.paket == PaketKredit.SMARTCASH && tenorBulan == 12
            state.copy(
                input = state.input.copy(
                    tenorBulan = tenorBulan,
                    pakaiADDB = if (disableAddb) false else state.input.pakaiADDB
                ),
                errorMessage = null
            )
        }
    }

    fun onJenisAsuransiChange(jenis: JenisAsuransi) {
        updateAndPersist { it.copy(input = it.input.copy(jenisAsuransi = jenis), errorMessage = null) }
    }

    fun onBungaChange(raw: String) {
        val sanitized = sanitizeDecimalInput(raw)
        updateAndPersist { it.copy(input = it.input.copy(bungaText = sanitized), errorMessage = null) }
    }

    fun onProvisiChange(raw: String) {
        val sanitized = sanitizeDecimalInput(raw)
        updateAndPersist { it.copy(input = it.input.copy(provisiText = sanitized), errorMessage = null) }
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
        updateAndPersist { it.copy(input = it.input.copy(asuransiMasukPH = checked)) }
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

        prefs?.saveCreditInput(current)

        CreditCalculator.calculate(current)
            .onSuccess { calcResult ->
                _uiState.update {
                    it.copy(
                        result = calcResult,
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

    fun onBackToInput() {
        _uiState.update { it.copy(currentScreen = AppScreen.INPUT, errorMessage = null) }
    }

    fun onResetForm() {
        prefs?.clearCreditInput()
        _uiState.value = CreditSimulationUiState()
    }

    fun applyAiCalculation(
        input: CreditSimulationInput,
        result: CreditSimulationResult,
        openResultScreen: Boolean = false
    ) {
        prefs?.saveCreditInput(input)
        _uiState.update { state ->
            state.copy(
                input = input,
                result = result,
                currentScreen = if (openResultScreen) AppScreen.RESULT else state.currentScreen,
                otrError = null,
                targetError = null,
                errorMessage = null
            )
        }
    }

    fun openResultScreen() {
        _uiState.update { state ->
            if (state.result != null) state.copy(currentScreen = AppScreen.RESULT) else state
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
