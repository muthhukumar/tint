import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose)
}

// Version: CI (release-apk.yml) passes VERSION_CODE / VERSION_NAME. Local builds use version.properties.
val versions = Properties().apply { rootProject.file("version.properties").inputStream().use { load(it) } }
fun versionInt(key: String) = versions.getProperty(key, "0").toInt()
val ciVersionCode = System.getenv("VERSION_CODE")?.toIntOrNull()
val ciVersionName = System.getenv("VERSION_NAME")?.takeIf { it.isNotBlank() }
val resolvedVersionCode = ciVersionCode ?: 1
val resolvedVersionName = ciVersionName ?: "${versionInt("versionMajor")}.${versionInt("versionMinor")}.${versionInt("versionPatch")}"

// Release signing: keystore.properties is git-ignored; CI writes it from secrets.
val keystoreFile = rootProject.file("keystore.properties")
val keystore = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) } }

android {
    namespace = "dev.tint.reference"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    defaultConfig {
        applicationId = "dev.tint.reference"
        minSdk = 26
        targetSdk = 36
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    signingConfigs {
        if (keystoreFile.exists()) create("release") {
            storeFile = rootProject.file(keystore.getProperty("storeFile"))
            storePassword = keystore.getProperty("storePassword")
            keyAlias = keystore.getProperty("keyAlias")
            keyPassword = keystore.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Without keystore.properties the release APK stays unsigned, and CI fails loudly.
            signingConfig = signingConfigs.findByName("release")
        }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // Tint from GitHub Packages, the way any app gets it; -PtintLocal builds against tint/ instead.
    if (providers.gradleProperty("tintLocal").isPresent) implementation(project(":tint")) else implementation(libs.tint)

    // UI tests run in apksim: scripts/ui-test.sh
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    debugImplementation(platform(libs.compose.bom))
    debugImplementation(libs.compose.ui.test.manifest)
}
