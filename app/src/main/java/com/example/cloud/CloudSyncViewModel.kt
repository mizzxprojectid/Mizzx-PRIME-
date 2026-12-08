package com.example.cloud

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    private val currentUserId: String? = null
) : ViewModel() {

    private var registrationAttempted = false

    val isSignedIn: Boolean
        get() = !currentUserId.isNullOrBlank()

    /** Total pengguna komunitas real-time (`stats/global`), bisa dibaca tanpa login Google. */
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

    /** Profil pribadi (`/users/{uid}`), hanya diamati ketika pengguna sudah masuk dengan Google. */
    val userProfile: StateFlow<CloudUiState<UserInfoProfile?>> =
        if (!currentUserId.isNullOrBlank()) {
            repository.observeUserProfile(currentUserId)
                .map<UserInfoProfile?, CloudUiState<UserInfoProfile?>> { CloudUiState.Success(it) }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing user profile", rootError)
                    emit(CloudUiState.Error(rootError.localizedMessage ?: "Gagal memuat info pengguna"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = CloudUiState.Loading
                )
        } else {
            MutableStateFlow<CloudUiState<UserInfoProfile?>>(CloudUiState.Success(null)).asStateFlow()
        }

    fun ensureUserRegistered(displayName: String?, appVersion: String, sdk: Int) {
        val uid = currentUserId?.takeIf { it.isNotBlank() } ?: return
        if (registrationAttempted) return
        registrationAttempted = true
        viewModelScope.launch {
            val result = repository.ensureUserRegistered(
                userId = uid,
                displayName = displayName,
                appVersion = appVersion,
                sdk = sdk
            )
            if (result.isFailure) {
                registrationAttempted = false
            }
        }
    }

    private companion object {
        const val TAG = "CloudSyncVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
