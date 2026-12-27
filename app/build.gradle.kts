import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.FailOnSeverity
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.gradle.api.tasks.testing.Test
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension

plugins {
    // Resolve from the root buildscript classpath so its transitive dependencies
    // retain the security pins while Kotlin DSL generates Android type-safe accessors.
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("dev.detekt")
    // Registers JacocoTaskExtension on JVM Test tasks for Robolectric agent options.
    id("jacoco")
}


val releaseKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH")

android {
    namespace = "com.volgatrail.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.volgatrail.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            storeFile = releaseKeystorePath?.let { file(it) }
            storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("ANDROID_KEY_ALIAS")
            keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
        }
    }

    buildTypes {
        debug {
            // Collect JaCoCo coverage for local JVM tests, including Robolectric.
            enableUnitTestCoverage = true
        }
        release {
            // Keep the release unit-test variant available under AGP 9.x.
            enableUnitTestCoverage = true
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    // Merge the test host activity into both application variants used by Robolectric.
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    releaseImplementation("androidx.compose.ui:ui-test-manifest")
}

detekt {
    buildUponDefaultConfig.set(true)
    allRules.set(false)
    parallel.set(true)
    failOnSeverity.set(FailOnSeverity.Never)
    config.setFrom(files("$rootDir/config/detekt/detekt.yml"))
}

// Robolectric defines app classes in a sandbox classloader without a CodeSource.
// JaCoCo skips those classes unless no-location instrumentation is enabled.
// Exclude JDK internals: instrumenting generated JDK classes can break the test JVM.
tasks.withType<Test>().configureEach {
    extensions.configure<JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

tasks.withType<Detekt>().configureEach {
    reports {
        html.required.set(true)
        checkstyle.required.set(true)
        sarif.required.set(true)
        markdown.required.set(false)
    }
}

// Resolve the complete debug runtime classpath into a workspace directory so
// Syft/Grype/OSV can inventory Maven artifacts rather than guessing from DEX.
val copyDebugRuntimeDependencies by tasks.registering(Copy::class) {
    from(configurations.getByName("debugRuntimeClasspath"))
    into(layout.buildDirectory.dir("dependency-inventory/debugRuntimeClasspath"))
}
