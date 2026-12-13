package com.katarem.yourvitality.domain.update

/** Where a build looks for newer versions of itself. */
enum class UpdateChannel {
    /** Signed builds published as GitHub Releases. */
    RELEASE,

    /** Debug builds that CI publishes as prereleases, one per pull request plus one for `master`. */
    DEBUG,
}

/** The build running on the device. */
data class InstalledBuild(
    val versionName: String,
    val versionCode: Long,
    val channel: UpdateChannel,
)

/** A build of the same channel that is newer than the installed one and can be installed over it. */
data class AvailableUpdate(
    val versionName: String,
    val versionCode: Long,
    /** Short human description: the release name, or the pull request a debug build comes from. */
    val title: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
)
