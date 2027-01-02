plugins {
    id("com.android.application")
    // The Flutter Gradle Plugin must be applied after the Android and Kotlin Gradle plugins.
    id("dev.flutter.flutter-gradle-plugin")
}

// Truly Suite Email (the user asked, 2026-12-23): mail accounts in one
// inbox, built from the truly_email library.
android {
    namespace = "com.trulysuite.email"
    compileSdk = 37
    ndkVersion = flutter.ndkVersion

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    defaultConfig {
        applicationId = "com.trulysuite.email"
        // Only the ABIs asked for (--target-platform), as the other apps.
        val abiOf = mapOf(
            "android-arm" to "armeabi-v7a",
            "android-arm64" to "arm64-v8a",
            "android-x64" to "x86_64",
        )
        val askedAbis = (project.findProperty("target-platform") as String?)
            ?.split(",")?.mapNotNull { abiOf[it.trim()] }.orEmpty()
        if (askedAbis.isNotEmpty()) {
            ndk {
                abiFilters.clear()
                abiFilters += askedAbis
            }
        }
        // Android 7 and up, as the other apps.
        minSdk = maxOf(flutter.minSdkVersion, 24)
        targetSdk = flutter.targetSdkVersion
        versionCode = flutter.versionCode
        versionName = flutter.versionName
    }

    // The Truly release key: one keystore for every Truly app, kept outside
    // the repo, named by the user's environment (TRULY_KEYSTORE_PATH,
    // TRULY_KEYSTORE_PASSWORD, TRULY_KEY_ALIAS, TRULY_KEY_PASSWORD, which
    // defaults to the store's).
    val releaseStore = System.getenv("TRULY_KEYSTORE_PATH")
        ?.takeIf { it.isNotBlank() && file(it).exists() }
    signingConfigs {
        if (releaseStore != null) {
            create("release") {
                storeFile = file(releaseStore)
                storePassword = System.getenv("TRULY_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("TRULY_KEY_ALIAS") ?: "truly"
                keyPassword = System.getenv("TRULY_KEY_PASSWORD")
                    ?: System.getenv("TRULY_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = if (releaseStore != null) {
                signingConfigs.getByName("release")
            } else {
                // A release build never goes out on the debug key: it stops.
                // Debug builds and flutter run still go.
                gradle.taskGraph.whenReady {
                    if (allTasks.any { it.name.contains("Release") }) {
                        throw GradleException("TRULY_KEYSTORE_PATH is not set (or its file is missing): no release build on the debug key.")
                    }
                }
                signingConfigs.getByName("debug")
            }
            // No R8 shrinking: shared_preferences_android is called from
            // Dart over JNI by name, and shrinking broke it in the Home
            // Screen (2026-10-20).
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

flutter {
    source = "../.."
}
