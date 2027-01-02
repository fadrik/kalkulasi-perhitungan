package com.example.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferences
import com.example.domain.ConversionMode
import com.example.domain.InstallmentTiming
import com.example.domain.InsuranceProjectionCalculator
import com.example.domain.InsuranceProjectionInput
import com.example.domain.InsuranceProjectionResult
import com.example.domain.InterestConversionInput
import com.example.domain.InterestConversionResult
import com.example.domain.InterestConverter
import com.example.model.InsuranceRider
import com.example.model.KategoriKendaraan
import com.example.model.MAX_INSURANCE_RIDERS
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
import java.util.Locale

@Immutable
data class InsuranceProjectionUiState(
    val input: InsuranceProjectionInput = InsuranceProjectionInput(),
    val result: InsuranceProjectionResult? = null,
    val otrError: String? = null
)

class InsuranceProjectionViewModel(
    private val prefs: AppPreferences? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        InsuranceProjectionUiState(
            input = prefs?.loadInsuranceInput() ?: InsuranceProjectionInput()
        )
    )
    val uiState: StateFlow<InsuranceProjectionUiState> = _uiState.asStateFlow()

    private var persistJob: Job? = null
    private var hasPendingSave = false

    private fun updateAndPersist(transform: (InsuranceProjectionUiState) -> InsuranceProjectionUiState) {
        var latestInput: InsuranceProjectionInput? = null
        _uiState.update { state ->
            val updated = transform(state)
            latestInput = updated.input
            updated
        }
        val inputToSave = latestInput ?: return
        if (prefs == null) return
        hasPendingSave = true
        persistJob?.cancel()
        persistJob = viewModelScope.launch(Dispatchers.IO) {
            delay(250)
            prefs.saveInsuranceInput(inputToSave)
            hasPendingSave = false
        }
    }

    override fun onCleared() {
        persistJob?.cancel()
        if (hasPendingSave) {
            prefs?.saveInsuranceInput(_uiState.value.input)
            hasPendingSave = false
        }
        super.onCleared()
    }

    fun onKategoriChange(kategori: KategoriKendaraan) {
        updateAndPersist { it.copy(input = it.input.copy(kategori = kategori)) }
    }

    fun onWilayahChange(wilayah: Wilayah) {
        updateAndPersist { it.copy(input = it.input.copy(wilayah = wilayah)) }
    }

    fun onOtrChange(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }
        updateAndPersist { it.copy(input = it.input.copy(otrText = digitsOnly), otrError = null) }
    }

    fun onTjhOptionChange(option: TjhOption) {
        updateAndPersist { it.copy(input = it.input.copy(tjhOption = option)) }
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
            state.copy(input = state.input.copy(selectedRiders = next))
        }
    }

    fun onClearRiders() {
        updateAndPersist { it.copy(input = it.input.copy(selectedRiders = emptySet())) }
    }

    fun onAsuransiLainChange(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }
        updateAndPersist { it.copy(input = it.input.copy(asuransiLainText = digitsOnly)) }
    }

    fun onTenorChange(tahun: Int) {
        updateAndPersist { it.copy(input = it.input.copy(tenorTahun = tahun)) }
    }

    fun onCalculate() {
        persistJob?.cancel()
        hasPendingSave = false
        prefs?.saveInsuranceInput(_uiState.value.input)
        InsuranceProjectionCalculator.calculate(_uiState.value.input)
            .onSuccess { res ->
                _uiState.update { it.copy(result = res, otrError = null) }
            }
            .onFailure { err ->
                _uiState.update { it.copy(otrError = err.message ?: "Masukkan Harga OTR terlebih dahulu") }
            }
    }

    fun onReset() {
        persistJob?.cancel()
        hasPendingSave = false
        prefs?.clearInsuranceInput()
        _uiState.value = InsuranceProjectionUiState()
    }

    fun applyAiCalculation(
        input: InsuranceProjectionInput,
        result: InsuranceProjectionResult
    ) {
        persistJob?.cancel()
        hasPendingSave = false
        prefs?.saveInsuranceInput(input)
        _uiState.update { it.copy(input = input, result = result, otrError = null) }
    }

    class Factory(private val prefs: AppPreferences) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return InsuranceProjectionViewModel(prefs) as T
        }
    }
}

@Immutable
data class InterestConverterUiState(
    val input: InterestConversionInput = InterestConversionInput(),
    val result: InterestConversionResult? = null,
    val errorMessage: String? = null
)

class InterestConverterViewModel(
    private val prefs: AppPreferences? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        InterestConverterUiState(
            input = prefs?.loadInterestInput() ?: InterestConversionInput()
        )
    )
    val uiState: StateFlow<InterestConverterUiState> = _uiState.asStateFlow()

    private var persistJob: Job? = null
    private var hasPendingSave = false

    private fun updateAndPersist(transform: (InterestConverterUiState) -> InterestConverterUiState) {
        var latestInput: InterestConversionInput? = null
        _uiState.update { state ->
            val updated = transform(state)
            latestInput = updated.input
            updated
        }
        val inputToSave = latestInput ?: return
        if (prefs == null) return
        hasPendingSave = true
        persistJob?.cancel()
        persistJob = viewModelScope.launch(Dispatchers.IO) {
            delay(250)
            prefs.saveInterestInput(inputToSave)
            hasPendingSave = false
        }
    }

    override fun onCleared() {
        persistJob?.cancel()
        if (hasPendingSave) {
            prefs?.saveInterestInput(_uiState.value.input)
            hasPendingSave = false
        }
        super.onCleared()
    }

    fun onModeChange(mode: ConversionMode) {
        updateAndPersist { it.copy(input = it.input.copy(mode = mode), errorMessage = null) }
    }

    fun onTimingChange(timing: InstallmentTiming) {
        updateAndPersist { it.copy(input = it.input.copy(timing = timing), errorMessage = null) }
    }

    fun onRateChange(raw: String) {
        val normalized = raw.replace(',', '.')
        val builder = StringBuilder()
        var dotSeen = false
        for (ch in normalized) {
            if (ch.isDigit()) builder.append(ch)
            else if (ch == '.' && !dotSeen) {
                if (builder.isEmpty()) builder.append('0')
                builder.append('.')
                dotSeen = true
            }
        }
        updateAndPersist { it.copy(input = it.input.copy(rateText = builder.toString()), errorMessage = null) }
    }

    fun onTenorChange(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }
        updateAndPersist { it.copy(input = it.input.copy(tenorBulanText = digitsOnly), errorMessage = null) }
    }

    fun onCalculate() {
        persistJob?.cancel()
        hasPendingSave = false
        prefs?.saveInterestInput(_uiState.value.input)
        InterestConverter.convert(_uiState.value.input)
            .onSuccess { res ->
                _uiState.update { it.copy(result = res, errorMessage = null) }
            }
            .onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message ?: "Input tidak valid.") }
            }
    }

    fun onSwapWithResult() {
        val currentResult = _uiState.value.result ?: return
        if (!currentResult.outputRateAnnual.isFinite() || currentResult.outputRateAnnual < 0.0) {
            _uiState.update { it.copy(errorMessage = "Hasil konversi tidak valid untuk ditukar.") }
            return
        }
        val nextMode = if (currentResult.mode == ConversionMode.FLAT_TO_EFF) {
            ConversionMode.EFF_TO_FLAT
        } else {
            ConversionMode.FLAT_TO_EFF
        }
        val formattedRate = String.format(Locale.US, "%.4f", currentResult.outputRateAnnual)
        _uiState.update {
            it.copy(
                input = it.input.copy(mode = nextMode, rateText = formattedRate),
                result = null,
                errorMessage = null
            )
        }
        onCalculate()
    }

    fun onReset() {
        persistJob?.cancel()
        hasPendingSave = false
        prefs?.clearInterestInput()
        _uiState.value = InterestConverterUiState()
    }

    fun applyAiCalculation(
        input: InterestConversionInput,
        result: InterestConversionResult
    ) {
        persistJob?.cancel()
        hasPendingSave = false
        prefs?.saveInterestInput(input)
        _uiState.update { it.copy(input = input, result = result, errorMessage = null) }
    }

    class Factory(private val prefs: AppPreferences) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return InterestConverterViewModel(prefs) as T
        }
    }
}
