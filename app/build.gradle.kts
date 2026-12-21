plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    // Screenshot-Tests (nur Unit-Tests, nicht in der APK)
    id("app.cash.paparazzi")
}

android {
    namespace = "dev.hiarni.gimbo.launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.hiarni.gimbo.launcher"
        minSdk = 22
        targetSdk = 35
        versionCode = 85
        versionName = "2.1.10"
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
        // Meldet jedes produceState, obwohl alle value setzen (Fehlerkennung der Compose-Lint-Regel mit dieser Kotlin-Version)
        disable += "ProduceStateDoesNotAssignValue"
    }
    kotlinOptions {
        jvmTarget = "17"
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
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.savedstate:savedstate-ktx:1.2.1")
    implementation("androidx.profileinstaller:profileinstaller:1.3.1")
    testImplementation("junit:junit:4.13.2")
}

// Unit-Tests nur für Debug: dort lassen sich die Screenshot-Haken (ui/Shot) setzen, im Release sind sie fest
androidComponents {
    beforeVariants(selector().withBuildType("release")) {
        (it as com.android.build.api.variant.HasHostTestsBuilder)
            .hostTests[com.android.build.api.variant.HostTestBuilder.UNIT_TEST_TYPE]?.enable = false
    }
}

// Screenshot-Tests (app/src/test/.../Shots.kt), Vergleichsbilder sind die README-Bilder in docs/ und docs/en/:
//   ./gradlew :app:verifyPaparazziDebug   vergleichen, bei Abweichung Fehler (Bilder und Differenzen in app/build/shots)
//   ./gradlew :app:recordPaparazziDebug   neu aufnehmen, geänderte README-Bilder nach docs/ schreiben
//   -Pshots.force=true                    alle README-Bilder schreiben, auch bei nur kleinen Abweichungen
//   -Pshots.tolerance=<Pixel>             erlaubte Zahl deutlich abweichender Pixel je Bild
// Der Bildvergleich (ShotHandler) braucht java.awt aus dem JDK, das Android sonst beim Kompilieren ausblendet
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    if (name.endsWith("UnitTestKotlin")) compilerOptions.noJdk.set(false)
}
tasks.withType<Test>().configureEach {
    // Paparazzis eigener Bilderordner bleibt leer, muss für das Plugin aber vorhanden sein
    file("src/test/snapshots").mkdirs()
    val docs = rootProject.layout.projectDirectory.dir("docs")
    inputs.files(fileTree(docs) { include("*.png", "en/*.png") }).withPropertyName("shotReferences").withPathSensitivity(PathSensitivity.RELATIVE)
    // Gleiche Uhrzeit und Datumsformate auf jedem Rechner (GitHub läuft auf UTC und Englisch)
    jvmArgs("-Duser.timezone=Europe/Berlin", "-Duser.language=de", "-Duser.country=DE", "-Dfile.encoding=UTF-8")
    systemProperty("gimbo.shots.docs", docs.asFile.path)
    val shots = layout.buildDirectory.dir("shots").get().asFile
    systemProperty("gimbo.shots.out", shots.path)
    doFirst { delete(shots) }
    providers.gradleProperty("shots.force").orNull?.let { systemProperty("gimbo.shots.force", it) }
    providers.gradleProperty("shots.tolerance").orNull?.let { systemProperty("gimbo.shots.tolerance", it) }
    // Meldung bei Abweichung vollständig zeigen, „Screenshot …“-Zeilen des Tests durchreichen
    testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
    addTestOutputListener { _, event -> if (event.message.startsWith("Screenshot")) logger.lifecycle(event.message.trimEnd()) }
}
