plugins {
  alias(libs.plugins.android.library)
  alias(libs.plugins.ksp)
}

// What the phone and the watch share: the timer, the saved plan, the sounds and the icons.
android {
  namespace = "fi.nikosavola.sofabell.core"
  compileSdk { version = release(37) { minorApiLevel = 2 } }

  defaultConfig { minSdk = 30 }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
  }

  testOptions { unitTests { isIncludeAndroidResources = true } }
}

kotlin { jvmToolchain(21) }

dependencies {
  api(libs.androidx.lifecycle.service)
  api(libs.kotlinx.coroutines.android)
  implementation(libs.androidx.appfunctions)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  ksp(libs.androidx.appfunctions.compiler)

  testImplementation(libs.androidx.test.core)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
}
