package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SavedSimulation
import com.example.data.SavedSimulationsRepository
import com.example.model.CreditSimulationResult
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SavedSimulationsUiState {
    data object Loading : SavedSimulationsUiState
    data class Success(val items: List<SavedSimulation>) : SavedSimulationsUiState
    data class Error(val message: String) : SavedSimulationsUiState
}

class SavedSimulationsViewModel(
    private val repository: SavedSimulationsRepository,
    private val currentUserId: String
) : ViewModel() {

    val simulationsState: StateFlow<SavedSimulationsUiState> =
        repository.observeSavedSimulations(currentUserId)
            .map<List<SavedSimulation>, SavedSimulationsUiState> { SavedSimulationsUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing saved simulations", rootError)
                emit(SavedSimulationsUiState.Error(rootError.message ?: "Failed to load saved simulations"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = SavedSimulationsUiState.Loading
            )

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _mutationError = MutableStateFlow<String?>(null)
    val mutationError: StateFlow<String?> = _mutationError.asStateFlow()

    fun saveCurrentSimulation(
        title: String,
        note: String?,
        result: CreditSimulationResult,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            _mutationError.value = null
            repository.saveSimulation(currentUserId, title, note, result)
                .onSuccess { onSaved() }
                .onFailure { err ->
                    _mutationError.value = err.localizedMessage ?: "Failed to save simulation"
                }
            _isMutating.value = false
        }
    }

    fun updateSimulationMeta(
        simulationId: String,
        title: String,
        note: String?,
        onUpdated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            _mutationError.value = null
            repository.updateSimulationMeta(currentUserId, simulationId, title, note)
                .onSuccess { onUpdated() }
                .onFailure { err ->
                    _mutationError.value = err.localizedMessage ?: "Failed to update simulation"
                }
            _isMutating.value = false
        }
    }

    fun deleteSimulation(simulationId: String) {
        viewModelScope.launch {
            _isMutating.value = true
            _mutationError.value = null
            repository.deleteSimulation(currentUserId, simulationId)
                .onFailure { err ->
                    _mutationError.value = err.localizedMessage ?: "Failed to delete simulation"
                }
            _isMutating.value = false
        }
    }

    fun clearMutationError() {
        _mutationError.value = null
    }

    private companion object {
        const val TAG = "SavedSimulationsVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
