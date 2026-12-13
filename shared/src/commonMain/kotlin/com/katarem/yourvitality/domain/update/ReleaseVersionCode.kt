package com.katarem.yourvitality.domain.update

/**
 * Android versionCode of a SemVer release, the same mapping the release build uses
 * (`androidApp/build.gradle.kts`): `major * 1_000_000 + minor * 1_000 + patch`.
 */
object ReleaseVersionCode {
    private const val MAJOR_FACTOR = 1_000_000L
    private const val MINOR_FACTOR = 1_000L
    private val semVer = Regex("""^(\d+)\.(\d{1,3})\.(\d{1,3})$""")

    /** The versionCode of `1.2.3` (an optional leading `v` is allowed), or `null` if it is not a plain version. */
    fun of(version: String): Long? {
        val (major, minor, patch) =
            semVer.matchEntire(version.removePrefix("v"))?.destructured ?: return null
        return major.toLong() * MAJOR_FACTOR + minor.toLong() * MINOR_FACTOR + patch.toLong()
    }
}
