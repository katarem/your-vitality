package com.katarem.yourvitality.ui.update

import com.katarem.yourvitality.domain.update.AvailableUpdate
import com.katarem.yourvitality.domain.update.UpdateChannel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * App updates: the installed build, the newer builds found and the download in progress.
 * [showLaunchPrompt] is set once when the automatic check at start-up finds an update.
 */
data class UpdatesUiState(
    val installedVersion: String,
    val channel: UpdateChannel,
    val check: UpdateCheck = UpdateCheck.IDLE,
    val updates: ImmutableList<AvailableUpdate> = persistentListOf(),
    val download: UpdateDownload? = null,
    val message: UpdateMessage? = null,
    val showLaunchPrompt: Boolean = false,
)

enum class UpdateCheck {
    IDLE,
    CHECKING,

    /** The last check succeeded; [UpdatesUiState.updates] holds what it found, possibly nothing. */
    DONE,
}

/** [progress] goes from 0 to 1. */
data class UpdateDownload(
    val versionCode: Long,
    val progress: Float,
)

enum class UpdateMessage {
    CHECK_FAILED,
    DOWNLOAD_FAILED,
    INSTALL_FAILED,

    /** The system settings were opened so the user can allow this app to install updates. */
    INSTALL_PERMISSION_NEEDED,
}

sealed interface UpdatesEvent {
    data object CheckNow : UpdatesEvent

    data class Install(
        val versionCode: Long,
    ) : UpdatesEvent

    data object LaunchPromptDismissed : UpdatesEvent
}
