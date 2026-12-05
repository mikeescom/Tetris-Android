// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    // Not applied: AGP builds Kotlin itself. Declaring it here picks the Kotlin version, which
    // must be new enough to read Firebase Auth and Google ID (compiled with Kotlin 2.4).
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.google.services) apply false
}
