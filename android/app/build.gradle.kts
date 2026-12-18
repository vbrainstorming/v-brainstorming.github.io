plugins {
    id("com.android.application")
}

android {
    namespace = "com.floramerge.sanctuary"
    compileSdk = 36

    defaultConfig {
        // Permanent once the first bundle is uploaded to Google Play.
        applicationId = "com.floramerge.sanctuary"
        minSdk = 24
        targetSdk = 36
        // The GitHub workflow passes its run number, so every build is newer than the last.
        versionCode = (System.getenv("FLORA_VERSION_CODE") ?: "1").toInt()
        versionName = "1.2.0"
    }

    signingConfigs {
        getByName("debug") {
            // The phone test copy is signed with this fixed test key, kept in the repository on purpose,
            // so each new test build installs over the last one. It is not the Play upload key.
            storeFile = file("test-signing.keystore")
            storePassword = "android"
            keyAlias = "flora-test"
            keyPassword = "android"
        }
    }

    buildTypes {
        getByName("debug") {
            // The phone test copy: its own app id, so it installs next to the Play version.
            applicationIdSuffix = ".test"
            versionNameSuffix = "-test"
        }
        getByName("release") {
            // The bundle comes out unsigned: it is signed afterwards with the Play upload key,
            // which never goes in this public repository (see README.md, "Signing").
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}
