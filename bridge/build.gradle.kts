// Gimbo Home-Brücke: kleine Helfer-App für Android-TV-Fernseher mit einem Fire TV Stick am HDMI-Eingang
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "dev.hiarni.gimbo.bridge"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.hiarni.gimbo.bridge"
        minSdk = 22
        targetSdk = 35
        versionCode = 8
        versionName = "1.7"
    }

    signingConfigs {
        create("gimbo") {
            storeFile = file("../app/gimbo.keystore")
            storePassword = "gimbolauncher"
            keyAlias = "gimbo"
            keyPassword = "gimbolauncher"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("gimbo")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("gimbo")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        // Aufrufe neuerer Android-APIs ohne Abfrage brechen den Build ab (Fire OS 5 = API 22 muss laufen)
        fatal += setOf("NewApi", "InlinedApi")
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}
