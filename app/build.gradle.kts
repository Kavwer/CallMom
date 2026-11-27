plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "dk.kasper.callmom"
    compileSdk = 35

    defaultConfig {
        applicationId = "dk.kasper.callmom"
        minSdk = 29          // Android 10+ (the Doro Aurora A10 runs Android 14)
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

// Name the APK file CallMom-debug.apk / CallMom-release.apk
base.archivesName.set("CallMom")

// No external libraries – just Android itself. Keeps the app small and stable.
