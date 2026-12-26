plugins {
    id("com.android.application") version "9.5.3" apply false
    // Keep the Kotlin compiler within the current CodeQL Java/Kotlin extractor's
    // supported range while retaining AGP 9.5 built-in Kotlin integration.
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
    id("dev.detekt") version "2.0.0-alpha.8" apply false
}
