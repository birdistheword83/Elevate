import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Fester Signierschlüssel: jede neue APK installiert sich als Update über die alte (Daten bleiben).
// Passwort aus Umgebungsvariable (GitHub-Secret) oder lokal aus signing/keystore.properties (nicht im Repo).
val signingProps = Properties().apply {
    val f = rootProject.file("signing/keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val signingPassword: String? = (System.getenv("SIGNING_STORE_PASSWORD") ?: signingProps.getProperty("password"))
    ?.takeIf { it.isNotBlank() }

// Laufnummer: GitHub-Laufnummer oder lokal aus version.properties
val buildNumber: Int = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()
    ?: Properties().apply {
        val f = rootProject.file("version.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }.getProperty("build")?.toIntOrNull() ?: 1

android {
    namespace = "ch.kevin.tinywins"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "ch.kevin.tinywins"
        minSdk = 29
        targetSdk = 37
        versionCode = buildNumber
        versionName = "1.0.0"
    }

    signingConfigs {
        if (signingPassword != null) {
            create("tinywins") {
                storeFile = rootProject.file("signing/tinywins-release.p12")
                storeType = "pkcs12"
                storePassword = signingPassword
                keyAlias = "tinywins"
                keyPassword = signingPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = if (signingPassword != null) signingConfigs.getByName("tinywins") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)

    testImplementation(libs.junit)
    testImplementation(libs.orgjson)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
