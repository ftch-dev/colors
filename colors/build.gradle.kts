@file:OptIn(ExperimentalKotlinGradlePluginApi::class, ExperimentalWasmDsl::class)

import org.jetbrains.compose.ComposePlugin
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.android.library)
}

group = "dev.ftch"
version = "1.0.0"

kotlin {
    explicitApi()

    // Apps with Kotlin 2.2 can use the library too.
    coreLibrariesVersion = "2.2.20"
    compilerOptions {
        languageVersion = KotlinVersion.KOTLIN_2_2
        apiVersion = KotlinVersion.KOTLIN_2_2
    }

    android {
        namespace = "dev.ftch.colors"
        compileSdk = 36
        minSdk = 24
        compilerOptions { jvmTarget = JvmTarget.JVM_11 }
    }
    jvm {
        compilerOptions { jvmTarget = JvmTarget.JVM_11 }
    }
    iosArm64()
    iosSimulatorArm64()
    wasmJs { browser() }

    applyDefaultHierarchyTemplate {
        common {
            group("skiko") {
                withJvm()
                withIos()
                withWasmJs()
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.compose.foundation)
        }
        wasmJsMain.dependencies {
            // On WebAssembly, the standard library must have the version of the compiler.
            implementation(kotlin("stdlib", libs.versions.kotlin.get()))
        }
        commonTest.dependencies {
            implementation(kotlin("test", libs.versions.kotlin.get()))
        }
        jvmTest.dependencies {
            implementation(ComposePlugin.DesktopDependencies.currentOs)
            implementation(libs.compose.ui.test)
        }
    }
}
