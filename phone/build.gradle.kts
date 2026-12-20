// Gimbo Einrichtung: Handy-App (Android), die den Gimbo Launcher ohne PC auf dem Fire TV einrichtet.
// Sie findet den Fire TV im WLAN, verbindet sich per ADB (dort einmal „Zulassen“), lädt die neueste Version von GitHub,
// installiert sie und setzt dieselben Freigaben wie das Einrichtungsskript.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    // Screenshots für die README (nur Unit-Tests, nicht in der APK)
    id("app.cash.paparazzi")
}

android {
    namespace = "dev.hiarni.gimbo.setup"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.hiarni.gimbo.setup"
        minSdk = 24
        targetSdk = 35
        versionCode = 10
        versionName = "1.9"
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
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("gimbo") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    lint {
        fatal += setOf("NewApi", "InlinedApi")
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    // ADB-Client in Kotlin: verbindet sich übers WLAN mit dem Fire TV
    implementation("dev.mobile:dadb:2.0.0")
    testImplementation("junit:junit:4.13.2")
}

// Unit-Tests (Screenshots) nur für Debug
androidComponents {
    beforeVariants(selector().withBuildType("release")) { it.enableUnitTest = false }
}
// Das Zusammensetzen der Bilder braucht java.awt aus dem JDK, das Android sonst beim Kompilieren ausblendet
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    if (name.endsWith("UnitTestKotlin")) compilerOptions.noJdk.set(false)
}
tasks.withType<Test>().configureEach {
    file("src/test/snapshots").mkdirs()
    jvmArgs("-Dfile.encoding=UTF-8")
    systemProperty("gimbo.docs", rootProject.layout.projectDirectory.dir("docs").asFile.path)
    // Handtest gegen ein Gerät (DeviceTest): -Pgimbo.tv=<IP> -Pgimbo.apk=<APK>
    listOf("gimbo.tv", "gimbo.apk").forEach { k -> project.findProperty(k)?.let { systemProperty(k, it.toString()) } }
    outputs.upToDateWhen { false }
    testLogging { showStandardStreams = true }
    addTestOutputListener { _, event -> if (event.message.startsWith("Screenshot")) logger.lifecycle(event.message.trimEnd()) }
}
