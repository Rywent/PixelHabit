package com.rywent.pixelhabit.updates

import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

internal sealed interface UpdateState {
    data object Checking : UpdateState
    data object Current : UpdateState
    data class Available(val release: AppRelease) : UpdateState
    data class Downloading(val release: AppRelease, val bytes: Long = 0L) : UpdateState
    data class Ready(val update: DownloadedUpdate, val message: String? = null) : UpdateState
    data class Installing(val update: DownloadedUpdate, val confirmation: Intent? = null) : UpdateState
    data class Installed(val version: String) : UpdateState
    data class Failed(val message: String, val release: AppRelease? = null) : UpdateState
}

@HiltViewModel
internal class UpdateViewModel @Inject constructor(private val updates: GitHubUpdates) : ViewModel() {
    private val _state = MutableStateFlow<UpdateState?>(null)
    val state = _state.asStateFlow()
    val canInstall get() = updates.canInstall
    private var operation: Job? = null

    init {
        viewModelScope.launch {
            updateInstallResults.collect { result ->
                if (!updates.isCurrentSession(result.sessionId)) return@collect
                val installing = _state.value as? UpdateState.Installing
                if (result.status == PackageInstaller.STATUS_PENDING_USER_ACTION && result.confirmation != null) {
                    if (installing != null) _state.value = installing.copy(confirmation = result.confirmation)
                    return@collect
                }
                if (result.status == PackageInstaller.STATUS_SUCCESS) {
                    showInstalledUpdate()
                    return@collect
                }
                updates.clearSession(result.sessionId)
                if (installing != null) {
                    val message = when (result.status) {
                        PackageInstaller.STATUS_FAILURE_ABORTED -> "Installation was canceled. The APK is ready if you want to try again."
                        PackageInstaller.STATUS_FAILURE_CONFLICT -> "Android found a conflict with this installed copy."
                        PackageInstaller.STATUS_FAILURE_BLOCKED -> "Android blocked installation. Check your installation settings."
                        else -> "Android couldn’t install the update. You can try again."
                    }
                    _state.value = UpdateState.Ready(installing.update, message)
                }
            }
        }
    }

    fun onAppOpened() {
        if (showInstalledUpdate() || !updates.shouldCheck(System.currentTimeMillis())) return
        check(manual = false)
    }

    fun checkNow() = check(manual = true)

    private fun check(manual: Boolean) {
        if (_state.value is UpdateState.Installing) return
        if (operation?.isCompleted == false) {
            if (manual && _state.value == null) _state.value = UpdateState.Checking
            return
        }
        if (manual) _state.value = UpdateState.Checking
        operation = viewModelScope.launch {
            try {
                val release = updates.check()
                if (release != null) _state.value = UpdateState.Available(release)
                else if (_state.value == UpdateState.Checking) _state.value = UpdateState.Current
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_state.value == UpdateState.Checking) {
                    _state.value = UpdateState.Failed(e.userMessage("Couldn’t reach GitHub. Try again later."))
                }
            }
        }
    }

    fun download(release: AppRelease) {
        if (operation?.isCompleted == false) return
        _state.value = UpdateState.Downloading(release)
        operation = viewModelScope.launch {
            try {
                val update = updates.download(release) { bytes ->
                    _state.update { state ->
                        if (state is UpdateState.Downloading && state.release == release) state.copy(bytes = bytes)
                        else state
                    }
                }
                _state.value = UpdateState.Ready(update)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = UpdateState.Failed(e.userMessage("Couldn’t save the update APK. Try again."), release)
            }
        }
    }

    fun install(update: DownloadedUpdate) {
        if (operation?.isCompleted == false) return
        if (!update.file.isFile) {
            _state.value = UpdateState.Failed("The downloaded APK is no longer available.", update.release)
            return
        }
        _state.value = UpdateState.Installing(update)
        operation = viewModelScope.launch {
            try {
                updates.install(update)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = UpdateState.Ready(update, e.userMessage("Couldn’t open the Android installer."))
            }
        }
    }

    fun confirmationOpened() {
        val installing = _state.value as? UpdateState.Installing ?: return
        _state.value = installing.copy(confirmation = null)
    }

    fun confirmationFailed() {
        val installing = _state.value as? UpdateState.Installing ?: return
        updates.abandonCurrentSession()
        _state.value = UpdateState.Ready(installing.update, "Couldn’t open the Android installer.")
    }

    fun dismiss() {
        if (_state.value is UpdateState.Installing) return
        if (_state.value is UpdateState.Installed) updates.acknowledgeUpdate()
        if (_state.value is UpdateState.Downloading || _state.value is UpdateState.Checking) {
            operation?.cancel()
        }
        _state.value = null
    }

    private fun showInstalledUpdate(): Boolean {
        val version = updates.installedUpdate() ?: return false
        _state.value = UpdateState.Installed(version)
        return true
    }

    private fun Exception.userMessage(fallback: String): String =
        if (this is UpdateException) message ?: fallback else fallback
}
