package com.katarem.yourvitality.domain.food.pro

import okio.IOException

/**
 * A Pro model that is in memory only. A test may make the download fail with [downloadFailure]; the progress it reports
 * is [progressSteps].
 */
class FakeProFoodModel(
    installed: Boolean = false,
) : ProFoodModel {
    private var installed = installed

    var downloads = 0
        private set
    var deletes = 0
        private set
    var downloadFailure: IOException? = null
    var progressSteps: List<Long> = listOf(ProFoodModelSpec.SIZE_BYTES / 2, ProFoodModelSpec.SIZE_BYTES)

    override fun isInstalled(): Boolean = installed

    override suspend fun download(onProgress: (downloadedBytes: Long) -> Unit) {
        downloads++
        downloadFailure?.let { throw it }
        progressSteps.forEach(onProgress)
        installed = true
    }

    override suspend fun delete() {
        deletes++
        installed = false
    }
}
