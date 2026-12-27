import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
}

android {
  namespace = "fi.nikosavola.sofabell.wear"
  compileSdk { version = release(37) { minorApiLevel = 2 } }

  defaultConfig {
    minSdk = 30
    targetSdk = 37
    versionCode = 1002
    versionName = "0.2.0"
  }

  flavorDimensions += "listing"
  productFlavors {
    // Play wants the watch app under the same id as the phone app, with version codes of its own.
    create("play") {
      dimension = "listing"
      applicationId = "fi.nikosavola.sofabell"
    }
    // F-Droid has one app per id. Its listing is in src/watch/fastlane.
    create("watch") {
      dimension = "listing"
      applicationId = "fi.nikosavola.sofabell.wear"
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
      // Unsigned without a key, which is what F-Droid builds and compares.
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
  implementation(project(":core"))
  implementation(platform(libs.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.splashscreen)
  implementation(libs.compose.foundation)
  implementation(libs.compose.ui)
  implementation(libs.wear.compose.foundation)
  implementation(libs.wear.compose.material3)
  implementation(libs.wear.compose.navigation)
  implementation(libs.wear.ongoing)
  implementation(libs.wear.protolayout)
  implementation(libs.wear.protolayout.expression)
  implementation(libs.wear.protolayout.material3)
  implementation(libs.wear.tiles)

  testImplementation(platform(libs.compose.bom))
  testImplementation(libs.androidx.appfunctions)
  testImplementation(libs.androidx.test.core)
  testImplementation(libs.compose.ui.test.junit4)
  testImplementation(libs.junit)
  testImplementation(libs.robolectric)
  testImplementation(libs.wear.protolayout.expression.pipeline)
  testImplementation(libs.wear.protolayout.proto)
  testImplementation(libs.wear.protolayout.protobuf)
  testImplementation(libs.wear.tiles.testing)
  debugImplementation(platform(libs.compose.bom))
  debugImplementation(libs.compose.ui.test.manifest)
}
