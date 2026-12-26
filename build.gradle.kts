// Resolve AGP and the Compose Compiler Gradle plugin on the root buildscript
// classpath so their transitive dependencies can be pinned before app plugins apply.
buildscript {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }

    configurations.classpath {
        resolutionStrategy.eachDependency {
            val patchedVersion = when (requested.group to requested.name) {
                "org.bouncycastle" to "bcprov-jdk18on" -> "1.86"
                "org.bouncycastle" to "bcpkix-jdk18on" -> "1.86"
                "org.bouncycastle" to "bcutil-jdk18on" -> "1.86"
                "org.jdom" to "jdom2" -> "2.0.6.1"
                "com.google.guava" to "guava" -> "33.7.2-jre"
                "org.bitbucket.b_c" to "jose4j" -> "0.9.6"
                "org.apache.commons" to "commons-lang3" -> "3.21.0"
                "org.apache.httpcomponents" to "httpclient" -> "4.5.14"
                "org.apache.httpcomponents" to "httpmime" -> "4.5.14"
                else -> null
            }
            if (patchedVersion != null) {
                useVersion(patchedVersion)
                because("Pin vulnerable Android Gradle Plugin transitive dependencies to patched releases")
            }
        }
    }

    dependencies {
        classpath("com.android.tools.build:gradle:9.5.3")
        // Use the published plugin marker as a buildscript dependency. Applying
        // it from the app module's plugins block then avoids a second marker lookup.
        classpath("org.jetbrains.kotlin.plugin.compose:org.jetbrains.kotlin.plugin.compose.gradle.plugin:2.4.21")
    }
}

plugins {
    // Keep the Kotlin compiler within the current CodeQL Java/Kotlin extractor's
    // supported range while retaining AGP 9.5 built-in Kotlin integration.
    id("dev.detekt") version "2.0.0-alpha.7" apply false
}
