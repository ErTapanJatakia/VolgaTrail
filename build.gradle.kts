// Resolve AGP, Compose Compiler and Detekt plugins on the root buildscript
// classpath so plugin transitive dependencies can be pinned before app plugins apply.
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
                because("Pin vulnerable Gradle tooling transitive dependencies to patched releases")
            }
        }
    }

    dependencies {
        classpath("com.android.tools.build:gradle:9.5.3")
        classpath("org.jetbrains.kotlin.plugin.compose:org.jetbrains.kotlin.plugin.compose.gradle.plugin:2.4.21")
        // Resolve Detekt from this classpath too, avoiding a separately resolved
        // pluginManagement graph outside the root buildscript dependency rules.
        classpath("dev.detekt:dev.detekt.gradle.plugin:2.0.0-alpha.8")
    }
}

// Android tooling creates additional project configurations (notably lint and
// SDK tooling configurations) outside the root buildscript classpath. Apply the
// same patched-version policy to every project configuration as well.
allprojects {
    configurations.configureEach {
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
                because("Pin vulnerable Gradle tooling transitive dependencies to patched releases")
            }
        }
    }
}
