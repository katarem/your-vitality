package com.katarem.yourvitality.ui.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.katarem.yourvitality.domain.update.InstallRequest
import com.katarem.yourvitality.domain.update.InstalledBuild
import com.katarem.yourvitality.domain.update.UpdateInstaller
import com.katarem.yourvitality.domain.update.UpdateRepository
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okio.IOException

/**
 * Looks for newer builds once when the app starts, and again on demand, and installs the one the user picks.
 * It lives as long as the activity, so the start-up check runs once per launch and a download keeps going
 * while the user switches tabs.
 *
 * Network and installer failures are shown to the user as a message; the app has no logger to report them to.
 */
@Suppress("SwallowedException")
class UpdatesViewModel(
    installed: InstalledBuild,
    private val repository: UpdateRepository,
    private val installer: UpdateInstaller,
) : ViewModel() {
    private val mutableState =
        MutableStateFlow(UpdatesUiState(installedVersion = installed.versionName, channel = installed.channel))
    val state: StateFlow<UpdatesUiState> = mutableState.asStateFlow()

    init {
        check(isLaunchCheck = true)
        observeInstallFailures()
    }

    fun onEvent(event: UpdatesEvent) {
        when (event) {
            UpdatesEvent.CheckNow -> check(isLaunchCheck = false)
            is UpdatesEvent.Install -> install(event.versionCode)
            UpdatesEvent.LaunchPromptDismissed -> mutableState.update { it.copy(showLaunchPrompt = false) }
        }
    }

    private fun check(isLaunchCheck: Boolean) {
        if (state.value.check == UpdateCheck.CHECKING) return
        mutableState.update { it.copy(check = UpdateCheck.CHECKING, message = null) }
        viewModelScope.launch {
            try {
                val updates = repository.availableUpdates()
                mutableState.update {
                    it.copy(
                        check = UpdateCheck.DONE,
                        updates = updates.toImmutableList(),
                        showLaunchPrompt = isLaunchCheck && updates.isNotEmpty(),
                    )
                }
            } catch (error: IOException) {
                // A failed start-up check stays quiet: the app works offline and the user did not ask for it.
                mutableState.update {
                    it.copy(check = UpdateCheck.IDLE, message = if (isLaunchCheck) null else UpdateMessage.CHECK_FAILED)
                }
            }
        }
    }

    private fun install(versionCode: Long) {
        val current = state.value
        if (current.download != null) return
        val update = current.updates.firstOrNull { it.versionCode == versionCode } ?: return
        mutableState.update {
            it.copy(download = UpdateDownload(versionCode, progress = 0f), message = null, showLaunchPrompt = false)
        }
        viewModelScope.launch {
            val message =
                try {
                    val request =
                        installer.downloadAndInstall(update) { progress ->
                            mutableState.update { it.copy(download = it.download?.copy(progress = progress)) }
                        }
                    if (request ==
                        InstallRequest.NEEDS_INSTALL_PERMISSION
                    ) {
                        UpdateMessage.INSTALL_PERMISSION_NEEDED
                    } else {
                        null
                    }
                } catch (error: IOException) {
                    UpdateMessage.DOWNLOAD_FAILED
                }
            mutableState.update { it.copy(download = null, message = message) }
        }
    }

    private fun observeInstallFailures() {
        viewModelScope.launch {
            installer.installFailures.collect {
                mutableState.update { it.copy(message = UpdateMessage.INSTALL_FAILED) }
            }
        }
    }
}
