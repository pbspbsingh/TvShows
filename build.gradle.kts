// Top-level build file. Plugin versions are managed in gradle/libs.versions.toml.
//
// Kotlin support comes from AGP 9's built-in Kotlin (no kotlin-android plugin
// needed). The Compose compiler plugin version is kept in sync with the
// bundled KGP (2.2.10) — see gradle/libs.versions.toml.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ktlint)
}

ktlint {
    version.set(libs.versions.ktlint)
}
