package com.katarem.yourvitality

import com.katarem.yourvitality.domain.update.AvailableUpdate
import com.katarem.yourvitality.domain.update.InstallRequest
import com.katarem.yourvitality.domain.update.UpdateInstaller
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** Records the updates the app asks to install instead of downloading them. */
class FakeUpdateInstaller : UpdateInstaller {
    val installed = mutableListOf<AvailableUpdate>()

    override val installFailures: Flow<Unit> = emptyFlow()

    override suspend fun downloadAndInstall(
        update: AvailableUpdate,
        onProgress: (Float) -> Unit,
    ): InstallRequest {
        onProgress(1f)
        installed += update
        return InstallRequest.STARTED
    }
}
