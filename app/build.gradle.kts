import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
}

// The stores get android-13. `just build variant=android-11` is for older phones.
val variant = providers.gradleProperty("variant").getOrElse("android-13")

require(variant in listOf("android-13", "android-11")) { "Unknown variant: $variant" }

android {
  namespace = "fi.nikosavola.sofabell"
  compileSdk { version = release(37) { minorApiLevel = 2 } }

  defaultConfig {
    applicationId = "fi.nikosavola.sofabell"
    minSdk = 33
    targetSdk = 37
    versionCode = 4
    versionName = "0.2.1"
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  flavorDimensions += "listing"
  productFlavors {
    // F-Droid finds the listing of an app by its flavor, in src/phone/fastlane here.
    create("phone") { dimension = "listing" }
    // Leaves out what Google Play doesn't accept.
    create("play") { dimension = "listing" }
  }

  if (variant == "android-11") {
    defaultConfig {
      minSdk = 30
      versionNameSuffix = "-android11"
    }
  }

  // The tests run on a version that the variant is for.
  sourceSets["test"]
    .resources
    .directories
    .add(
      if (variant == "android-11") "src/testAndroid11/resources" else "src/testAndroid13/resources",
    )

  // The checks for older versions are for the Android 11 build.
  lint { disable += "ObsoleteSdkInt" }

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

  // A block that only Google can read. F-Droid refuses APKs that have it.
  dependenciesInfo { includeInApk = false }

  buildFeatures { compose = true }

  testOptions { unitTests { isIncludeAndroidResources = true } }
}

kotlin { jvmToolchain(21) }

dependencies {
  implementation(project(":core"))
  implementation(project(":ui"))
  implementation(platform(libs.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.process)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.compose.foundation)
  implementation(libs.compose.material3)
  implementation(libs.compose.ui)

  testImplementation(platform(libs.compose.bom))
  testImplementation(libs.androidx.appfunctions)
  testImplementation(libs.androidx.test.core)
  testImplementation(libs.compose.ui.test.junit4)
  testImplementation(libs.junit)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.compose.bom))
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.compose.ui.test.accessibility)
  androidTestImplementation(libs.compose.ui.test.junit4)
  debugImplementation(platform(libs.compose.bom))
  debugImplementation(libs.compose.ui.test.manifest)
}
