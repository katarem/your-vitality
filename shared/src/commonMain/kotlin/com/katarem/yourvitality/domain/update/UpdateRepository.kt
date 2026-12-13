package com.katarem.yourvitality.domain.update

import okio.IOException

/** Finds builds newer than the installed one. */
interface UpdateRepository {
    /**
     * Newer builds of the installed channel, newest first; empty when the installed build is up to date.
     * The release channel offers only the latest release; the debug channel offers every newer debug build.
     *
     * @throws IOException when the update source cannot be reached or answers with something unexpected.
     */
    suspend fun availableUpdates(): List<AvailableUpdate>
}
