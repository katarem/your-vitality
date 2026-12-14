plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

val releaseVersion: String? = providers.gradleProperty("releaseVersion").orNull

// CI debug builds: a versionCode that grows with every build, so each one installs over the previous one.
val ciVersionCode: Int? = providers.gradleProperty("ciVersionCode").orNull?.toInt()
val ciVersionName: String? = providers.gradleProperty("ciVersionName").orNull
val releaseKeystorePath: String? = providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull

/**
 * Maps a SemVer `major.minor.patch` to a monotonically increasing Android versionCode.
 * Minor and patch get three digits each; fail fast instead of silently colliding.
 */
fun versionCodeOf(version: String): Int {
    val (major, minor, patch) =
        version
            .substringBefore('-')
            .split('.')
            .map(String::toInt)
    require(minor < 1_000 && patch < 1_000) { "Cannot derive a versionCode from $version" }
    return major * 1_000_000 + minor * 1_000 + patch
}

android {
    namespace = "com.katarem.yourvitality"
    compileSdk {
        version =
            release(
                libs.versions.android.compileSdk
                    .get()
                    .toInt(),
            ) {
                minorApiLevel =
                    libs.versions.android.compileSdkMinor
                        .get()
                        .toInt()
            }
    }

    defaultConfig {
        applicationId = "com.katarem.yourvitality"
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
        targetSdk =
            libs.versions.android.targetSdk
                .get()
                .toInt()
        // CI injects the release version computed from the git tag; local builds use the fallback.
        versionName = releaseVersion ?: ciVersionName ?: "0.0.0-dev"
        versionCode = releaseVersion?.let(::versionCodeOf) ?: ciVersionCode ?: 1
    }

    buildFeatures {
        compose = true
        // The version and build type tell the in-app updater which channel to follow.
        buildConfig = true
    }

    androidResources {
        // LiteRT memory-maps the food model straight from the APK, which needs it stored uncompressed.
        noCompress += "tflite"
    }

    lint {
        // All UI lives in :shared, so lint it through the app.
        checkDependencies = true
        warningsAsErrors = false
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { test ->
            // The migration test builds a v1 database from the committed schema JSON.
            test.systemProperty("room.schemaDirectory", rootProject.file("shared/schemas").absolutePath)
            // The string parity test compares the English and Spanish resource files.
            test.systemProperty(
                "composeResources.directory",
                rootProject.file("shared/src/commonMain/composeResources").absolutePath,
            )
        }
    }

    signingConfigs {
        // A committed debug key, so debug APKs from any machine or CI run update each other in place
        // instead of failing with a signature mismatch. It is not a secret and signs nothing released.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        // Release signing only happens in CI, from repository secrets (see README).
        if (releaseKeystorePath != null) {
            create("release") {
                storeFile = file(releaseKeystorePath)
                storePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull
                keyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").orNull
                keyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull
            }
        }
    }

    buildTypes {
        debug {
            // Installs next to the released app, so testing a build never replaces the user's real data.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }
}

dependencies {
    implementation(projects.shared)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    // Types used by TestYourVitalityApplication to override the platform module.
    testImplementation(libs.kotlinx.datetime)
    testImplementation(libs.androidx.datastore.preferences.core)
    testImplementation(libs.okio)
    testImplementation(libs.kotlinx.coroutines.test)
    // Types used by TestYourVitalityApplication and the Room repository test to build the database.
    testImplementation(libs.androidx.room.runtime)
    testImplementation(libs.androidx.sqlite.framework)
    // Reads the committed Room schema JSON in the migration test.
    testImplementation(libs.kotlinx.serialization.json)
}
