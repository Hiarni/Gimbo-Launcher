// Kachel „Fire TV Stick“: winzige App für Android-TV-Fernseher, die direkt auf den HDMI-Eingang des Sticks schaltet
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "dev.hiarni.gimbo.stick"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.hiarni.gimbo.stick"
        minSdk = 22
        targetSdk = 35
        versionCode = 4
        versionName = "1.3"
    }

    // Signatur: Schlüssel liegt nicht im Repo (lokal ~/.gradle/gradle.properties, bei GitHub als Secret).
    // Ohne Schlüssel (Dependabot-Zweige) baut Gradle mit dem Debug-Schlüssel; ein Release bricht dann ab.
    val gimboKey = providers.gradleProperty("gimboStoreFile").orNull
    signingConfigs {
        if (gimboKey != null) create("gimbo") {
            storeFile = file(gimboKey)
            storePassword = providers.gradleProperty("gimboStorePassword").get()
            keyAlias = "gimbo"
            keyPassword = storePassword
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.findByName("gimbo") ?: signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("gimbo") ?: signingConfigs.getByName("debug")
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
