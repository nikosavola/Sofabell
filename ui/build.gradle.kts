plugins {
  alias(libs.plugins.android.library)
  alias(libs.plugins.compose.compiler)
}

// What the apps with a big screen share: the colours and the running timer.
android {
  namespace = "fi.nikosavola.sofabell.ui"
  compileSdk { version = release(37) { minorApiLevel = 2 } }

  defaultConfig { minSdk = 30 }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
  }

  buildFeatures { compose = true }
}

kotlin { jvmToolchain(21) }

dependencies {
  api(project(":core"))
  api(platform(libs.compose.bom))
  api(libs.compose.foundation)
  api(libs.compose.material3)
  api(libs.compose.ui)
}
