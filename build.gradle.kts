// Resolve AGP on the root buildscript classpath so its transitive build-tool
// dependencies can be security-pinned before the plugin is applied by subprojects.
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
    }
}

plugins {
    // Keep the Kotlin compiler within the current CodeQL Java/Kotlin extractor's
    // supported range while retaining AGP 9.5 built-in Kotlin integration.
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
    id("dev.detekt") version "2.0.0-alpha.7" apply false
}
