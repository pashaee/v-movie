plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.google.services)
}

// Build configuration is driven by the environment so CI (GitHub Actions) can inject
// secrets/vars without touching the sources, while local builds keep working with the
// previous defaults when nothing is configured.
fun envOrNull(name: String): String? = System.getenv(name)?.trim()?.takeIf { it.isNotEmpty() }

fun envOrDefault(name: String, defaultValue: String): String = envOrNull(name) ?: defaultValue

// Escapes a plain value so it can be embedded as a Java/Kotlin string literal.
fun quotedLiteral(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

// Release signing: no private key is committed to the repository.
// - CI / local machines can export VMOVIE_KEYSTORE (path), VMOVIE_KEYSTORE_PASSWORD,
//   VMOVIE_KEY_ALIAS (defaults to "vmovie" when an upload key is set) and VMOVIE_KEY_PASSWORD
//   to sign with a real upload key.
// - Otherwise the local Android debug keystore is used, which keeps `assembleRelease`
//   working out of the box for internal test builds (never publish such an APK to a store).
val debugKeystoreFile = File(System.getProperty("user.home"), ".android/debug.keystore")
val uploadKeystorePath = envOrNull("VMOVIE_KEYSTORE")
// The release workflow exports VMOVIE_REQUIRE_UPLOAD_KEY=true, so a release build can never fall
// back to the local debug keystore by accident: the upload key becomes mandatory and a missing
// VMOVIE_KEYSTORE fails the build immediately instead of producing a debug-signed release APK.
val requireUploadKey = envOrNull("VMOVIE_REQUIRE_UPLOAD_KEY")?.equals("true", ignoreCase = true) == true
val releaseKeystoreFile: File? = when {
    uploadKeystorePath != null -> File(uploadKeystorePath).also { keystore ->
        require(keystore.exists()) { "VMOVIE_KEYSTORE points to a missing keystore: ${keystore.absolutePath}" }
    }
    requireUploadKey -> error("VMOVIE_REQUIRE_UPLOAD_KEY=true requires VMOVIE_KEYSTORE to be set")
    debugKeystoreFile.exists() -> debugKeystoreFile
    else -> null
}
val usingUploadKey = uploadKeystorePath != null
val releaseStorePassword = envOrNull("VMOVIE_KEYSTORE_PASSWORD")
    ?: if (usingUploadKey) error("VMOVIE_KEYSTORE_PASSWORD is required when VMOVIE_KEYSTORE is set") else "android"
val releaseKeyAlias = envOrNull("VMOVIE_KEY_ALIAS")
    ?: if (usingUploadKey) "vmovie" else "androiddebugkey"
val releaseKeyPassword = envOrNull("VMOVIE_KEY_PASSWORD")
    ?: if (usingUploadKey) error("VMOVIE_KEY_PASSWORD is required when VMOVIE_KEYSTORE is set") else "android"

val appVersionName = envOrDefault("VMOVIE_VERSION_NAME", "1.0.0")
val appVersionCode = envOrNull("VMOVIE_VERSION_CODE")?.toIntOrNull() ?: 1

android {
    namespace = "com.example.v_movie"
    compileSdk {
        version = release(37)
    }

    // Universal APK policy: `splits` and `abiFilters` are intentionally NOT configured, so
    // `assembleDebug` / `assembleRelease` produce one APK that contains every ABI provided by
    // the dependencies (works from minSdk 24 / Android 7 up to compileSdk 37, phone/tablet/TV).
    defaultConfig {
        applicationId = "com.example.v_movie"
        minSdk = 24
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Public API key kept in BuildConfig only (never hardcoded inside classes).
        buildConfigField("String", "API_KEY", quotedLiteral(envOrDefault("API_KEY", "4F5A9C3D9A86FA54EACEDDD635185")))

        // Primary server first, then the failover servers (order matters).
        buildConfigField(
            "String",
            "API_BASE_PRIMARY",
            quotedLiteral(envOrDefault("API_BASE_PRIMARY", "https://server-hi-speed-iran.info/api/")),
        )
        buildConfigField(
            "String",
            "API_BASE_FAILOVER_1",
            quotedLiteral(envOrDefault("API_BASE_FAILOVER_1", "https://hostinnegar.com/api/")),
        )
        buildConfigField(
            "String",
            "API_BASE_FAILOVER_2",
            quotedLiteral(envOrDefault("API_BASE_FAILOVER_2", "https://windowsdiba.info/api/")),
        )

        // Playlist of the primary (Persian) live TV category. The default is the same public
        // iptv-org playlist the app has always used, so setting the CI Variable / env var only
        // swaps the source without changing behaviour; a blank value falls back to this default.
        buildConfigField(
            "String",
            "IPTV_PLAYLIST_URL",
            quotedLiteral(envOrDefault("IPTV_PLAYLIST_URL", "https://iptv-org.github.io/iptv/languages/fas.m3u")),
        )

        // Telegram channel shown as a card in the side drawer (change here, not in UI code).
        buildConfigField(
            "String",
            "TELEGRAM_CHANNEL_URL",
            quotedLiteral(envOrDefault("TELEGRAM_CHANNEL_URL", "https://t.me/Vmoviee")),
        )
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    signingConfigs {
        releaseKeystoreFile?.let { keystore ->
            create("release") {
                storeFile = keystore
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isDebuggable = false
            // Uses the release keystore when available (see top of file), otherwise the
            // output APK/AAB stays unsigned and `assembleRelease` still succeeds.
            releaseKeystoreFile?.let { signingConfig = signingConfigs.getByName("release") }
            optimization {
                enable = true
                // Measured in the phase-2 audit (release build, same sources):
                //   scope = app+androidx+kotlin+kotlinx -> mapping 56.7 MB, APK  7.1 MB
                //   scope = app+androidx.compose       -> mapping 31.4 MB, APK 10.8 MB
                //   scope = app only                   -> mapping  4.4 MB, APK 15.3 MB
                // packageScope decides which packages R8 shrinks/obfuscates, so narrowing it
                // trades a smaller mapping.txt (a CI artifact, uploaded compressed) for a much
                // larger APK on every user's device. The wide scope is kept on purpose.
                packageScope = setOf(
                    "com.example.v_movie.**",
                    "androidx.**",
                    "kotlin.**",
                    "kotlinx.**",
                )
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

ksp {
    // Exports the Room schema so migrations can be verified against the real table definitions.
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // AndroidX base
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    // Lifecycle + ViewModel (MVVM + StateFlow)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Navigation + TV
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.tv.material)

    // Dependency injection
    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.navigation.compose)
    ksp(libs.hilt.compiler)

    // Networking (weak-internet friendly)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    // Local cache
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Images
    implementation(libs.coil.compose)

    // Media3 / ExoPlayer
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.hls)
    // DASH + SmoothStreaming modules are required: several live channels advertise .mpd/.ism
    // manifests and without them `setMediaItem` throws IllegalStateException (a real crash).
    implementation(libs.androidx.media3.exoplayer.dash)
    implementation(libs.androidx.media3.exoplayer.smoothstreaming)
    // Routes every stream request of the player through the app OkHttp client (DNS cache + retry).
    implementation(libs.androidx.media3.datasource.okhttp)
    implementation(libs.androidx.media3.ui)

    // Firebase Analytics (reads app/google-services.json; package_name must match applicationId)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)

    // Tests
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
