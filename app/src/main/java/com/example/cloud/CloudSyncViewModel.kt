package com.example.cloud

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ShellScriptEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CloudSyncViewModel(
    private val repository: CloudSyncRepository,
    private val currentUserId: String
) : ViewModel() {

    private var registrationAttempted = false

    val globalUserCount: StateFlow<CloudUiState<Long>> = repository.observeGlobalUserCount()
        .map<Long, CloudUiState<Long>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing global user count", rootError)
            emit(CloudUiState.Error(rootError.localizedMessage ?: "Gagal memuat total pengguna"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = CloudUiState.Loading
        )

    val cloudScripts: StateFlow<CloudUiState<List<CloudScript>>> =
        repository.observeCloudScripts(currentUserId)
            .map<List<CloudScript>, CloudUiState<List<CloudScript>>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing cloud scripts", rootError)
                emit(CloudUiState.Error(rootError.localizedMessage ?: "Gagal memuat cadangan skrip"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = CloudUiState.Loading
            )

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun ensureUserRegistered(displayName: String?, appVersion: String, sdk: Int) {
        if (registrationAttempted) return
        registrationAttempted = true
        viewModelScope.launch {
            val result = repository.ensureUserRegistered(
                userId = currentUserId,
                displayName = displayName,
                appVersion = appVersion,
                sdk = sdk
            )
            if (result.isFailure) {
                registrationAttempted = false
            }
        }
    }

    fun backupLocalScripts(scripts: List<ShellScriptEntity>, onResult: (String) -> Unit = {}) {
        if (_isSyncing.value) return
        if (scripts.isEmpty()) {
            val msg = "Belum ada module atau skrip lokal untuk dicadangkan."
            _statusMessage.value = msg
            onResult(msg)
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            val result = repository.backupScripts(currentUserId, scripts)
            _isSyncing.value = false
            val msg = result.fold(
                onSuccess = { count -> "$count skrip berhasil dicadangkan ke Firebase Cloud." },
                onFailure = { err ->
                    val root = unwrapFirestoreError(err) ?: err
                    "Gagal mencadangkan skrip: ${root.localizedMessage ?: "kesalahan jaringan"}"
                }
            )
            _statusMessage.value = msg
            onResult(msg)
        }
    }

    fun deleteCloudScript(scriptId: String, onResult: (String) -> Unit = {}) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val result = repository.deleteCloudScript(currentUserId, scriptId)
            _isSyncing.value = false
            val msg = result.fold(
                onSuccess = { "Cadangan skrip dihapus dari cloud." },
                onFailure = { err ->
                    val root = unwrapFirestoreError(err) ?: err
                    "Gagal menghapus cadangan: ${root.localizedMessage ?: "kesalahan"}"
                }
            )
            _statusMessage.value = msg
            onResult(msg)
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private companion object {
        const val TAG = "CloudSyncVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
