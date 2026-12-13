package com.katarem.yourvitality.ui.update

import com.katarem.yourvitality.domain.update.AvailableUpdate
import com.katarem.yourvitality.domain.update.InstallRequest
import com.katarem.yourvitality.domain.update.InstalledBuild
import com.katarem.yourvitality.domain.update.UpdateChannel
import com.katarem.yourvitality.domain.update.UpdateInstaller
import com.katarem.yourvitality.domain.update.UpdateRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okio.IOException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class UpdatesViewModelTest {
    private val repository = FakeUpdateRepository()
    private val installer = FakeUpdateInstaller()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun updateFoundAtLaunchIsListedAndPrompted() =
        runTest {
            repository.result = { listOf(newerBuild) }

            val viewModel = createViewModel()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(UpdateCheck.DONE, state.check)
            assertEquals(listOf(newerBuild), state.updates)
            assertTrue(state.showLaunchPrompt)
        }

    @Test
    fun dismissingThePromptKeepsTheUpdateListed() =
        runTest {
            repository.result = { listOf(newerBuild) }
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onEvent(UpdatesEvent.LaunchPromptDismissed)

            assertFalse(viewModel.state.value.showLaunchPrompt)
            assertEquals(listOf(newerBuild), viewModel.state.value.updates)
        }

    @Test
    fun noUpdateMeansUpToDateWithoutPrompt() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            assertEquals(UpdateCheck.DONE, viewModel.state.value.check)
            assertTrue(
                viewModel.state.value.updates
                    .isEmpty(),
            )
            assertFalse(viewModel.state.value.showLaunchPrompt)
        }

    @Test
    fun failedLaunchCheckStaysQuiet() =
        runTest {
            repository.result = { throw IOException("offline") }

            val viewModel = createViewModel()
            advanceUntilIdle()

            assertEquals(UpdateCheck.IDLE, viewModel.state.value.check)
            assertNull(viewModel.state.value.message)
        }

    @Test
    fun failedManualCheckShowsAnErrorAndCanBeRetried() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()
            repository.result = { throw IOException("offline") }

            viewModel.onEvent(UpdatesEvent.CheckNow)
            advanceUntilIdle()
            assertEquals(UpdateMessage.CHECK_FAILED, viewModel.state.value.message)

            repository.result = { listOf(newerBuild) }
            viewModel.onEvent(UpdatesEvent.CheckNow)
            advanceUntilIdle()
            assertNull(viewModel.state.value.message)
            assertEquals(listOf(newerBuild), viewModel.state.value.updates)
            assertFalse(viewModel.state.value.showLaunchPrompt, "Only the start-up check prompts")
        }

    @Test
    fun installDownloadsWithProgressAndHandsOverToTheInstaller() =
        runTest {
            repository.result = { listOf(newerBuild) }
            val viewModel = createViewModel()
            advanceUntilIdle()
            val finishDownload = CompletableDeferred<InstallRequest>()
            installer.onDownload = { onProgress ->
                onProgress(0.5f)
                finishDownload.await()
            }

            viewModel.onEvent(UpdatesEvent.Install(newerBuild.versionCode))
            runCurrent()
            assertEquals(UpdateDownload(newerBuild.versionCode, progress = 0.5f), viewModel.state.value.download)

            finishDownload.complete(InstallRequest.STARTED)
            advanceUntilIdle()
            assertEquals(listOf(newerBuild), installer.requested)
            assertNull(viewModel.state.value.download)
            assertNull(viewModel.state.value.message)
        }

    @Test
    fun failedDownloadShowsAnError() =
        runTest {
            repository.result = { listOf(newerBuild) }
            val viewModel = createViewModel()
            advanceUntilIdle()
            installer.onDownload = { throw IOException("connection reset") }

            viewModel.onEvent(UpdatesEvent.Install(newerBuild.versionCode))
            advanceUntilIdle()

            assertNull(viewModel.state.value.download)
            assertEquals(UpdateMessage.DOWNLOAD_FAILED, viewModel.state.value.message)
        }

    @Test
    fun missingInstallPermissionIsExplained() =
        runTest {
            repository.result = { listOf(newerBuild) }
            val viewModel = createViewModel()
            advanceUntilIdle()
            installer.onDownload = { InstallRequest.NEEDS_INSTALL_PERMISSION }

            viewModel.onEvent(UpdatesEvent.Install(newerBuild.versionCode))
            advanceUntilIdle()

            assertEquals(UpdateMessage.INSTALL_PERMISSION_NEEDED, viewModel.state.value.message)
        }

    @Test
    fun installerFailureIsShown() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            installer.failures.emit(Unit)
            advanceUntilIdle()

            assertEquals(UpdateMessage.INSTALL_FAILED, viewModel.state.value.message)
        }

    private fun createViewModel() =
        UpdatesViewModel(
            installed = InstalledBuild(versionName = "1.1.0", versionCode = 1_001_000, channel = UpdateChannel.RELEASE),
            repository = repository,
            installer = installer,
        )

    private class FakeUpdateRepository : UpdateRepository {
        var result: () -> List<AvailableUpdate> = { emptyList() }

        override suspend fun availableUpdates(): List<AvailableUpdate> = result()
    }

    private class FakeUpdateInstaller : UpdateInstaller {
        val failures = MutableSharedFlow<Unit>()
        val requested = mutableListOf<AvailableUpdate>()
        var onDownload: suspend ((Float) -> Unit) -> InstallRequest = { InstallRequest.STARTED }

        override val installFailures = failures

        override suspend fun downloadAndInstall(
            update: AvailableUpdate,
            onProgress: (Float) -> Unit,
        ): InstallRequest {
            requested += update
            return onDownload(onProgress)
        }
    }

    private companion object {
        val newerBuild =
            AvailableUpdate(
                versionName = "1.2.0",
                versionCode = 1_002_000,
                title = "v1.2.0",
                apkUrl = "https://github.com/katarem/your-vitality/releases/download/v1.2.0/your-vitality-1.2.0.apk",
                apkSizeBytes = 12_000_000,
            )
    }
}
