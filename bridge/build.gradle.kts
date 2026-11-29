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
        versionCode = 1
        versionName = "1.0"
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
    kotlinOptions {
        jvmTarget = "17"
    }
}
