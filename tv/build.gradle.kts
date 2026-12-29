import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
}

android {
  namespace = "fi.nikosavola.sofabell.tv"
  compileSdk { version = release(37) { minorApiLevel = 2 } }

  defaultConfig {
    minSdk = 30
    targetSdk = 37
    versionCode = 2002
    versionName = "0.2.0"
  }

  flavorDimensions += "listing"
  productFlavors {
    // Play wants the TV app under the same id as the phone app, with version codes of its own.
    create("play") {
      dimension = "listing"
      applicationId = "fi.nikosavola.sofabell"
    }
    // F-Droid has one app per id. Its listing will be in src/tv/fastlane.
    create("tv") {
      dimension = "listing"
      applicationId = "fi.nikosavola.sofabell.tv"
    }
  }

  androidResources { localeFilters += "en" }

  signingConfigs {
    val keyProperties = rootProject.file("keystore.properties")
    if (keyProperties.exists()) {
      create("upload") {
        val key = Properties()
        keyProperties.inputStream().use { key.load(it) }
        storeFile = rootProject.file(requireNotNull(key.getProperty("storeFile")))
        storePassword = key.getProperty("storePassword")
        keyAlias = key.getProperty("keyAlias")
        keyPassword = key.getProperty("keyPassword")
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
      // Unsigned without a key. F-Droid builds it like that and signs it.
      signingConfigs.findByName("upload")?.let { signingConfig = it }
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
  }

  dependenciesInfo { includeInApk = false }

  buildFeatures { compose = true }

  testOptions { unitTests { isIncludeAndroidResources = true } }
}

kotlin { jvmToolchain(21) }

dependencies {
  implementation(project(":ui"))
  implementation(platform(libs.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)

  testImplementation(platform(libs.compose.bom))
  testImplementation(libs.androidx.test.core)
  testImplementation(libs.compose.ui.test.junit4)
  testImplementation(libs.junit)
  testImplementation(libs.robolectric)
  debugImplementation(platform(libs.compose.bom))
  debugImplementation(libs.compose.ui.test.manifest)
}
