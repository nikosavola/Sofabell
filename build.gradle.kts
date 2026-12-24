plugins {
  alias(libs.plugins.android.application) apply false
  // Only sets the version that AGP's built-in Kotlin compiles with. Applying it is an error.
  alias(libs.plugins.kotlin.android) apply false
  alias(libs.plugins.compose.compiler) apply false
  alias(libs.plugins.ksp) apply false
  alias(libs.plugins.ktfmt) apply false
  alias(libs.plugins.ktlint) apply false
  alias(libs.plugins.detekt) apply false
}
