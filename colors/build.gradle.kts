@file:OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)

import org.jetbrains.compose.ComposePlugin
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

    // Apps with an older Kotlin can use the library too.
    coreLibrariesVersion = "2.2.20"
    compilerOptions {
        languageVersion = KotlinVersion.KOTLIN_2_2
        apiVersion = KotlinVersion.KOTLIN_2_2
        freeCompilerArgs.add("-Xexpect-actual-classes")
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

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            api(libs.compose.foundation)
        }
        commonTest.dependencies {
            implementation(kotlin("test", libs.versions.kotlin.get()))
        }
        wasmJsMain.dependencies {
            // Unlike the JVM, WebAssembly needs the library of the compiler's own version.
            implementation(kotlin("stdlib", libs.versions.kotlin.get()))
        }
        jvmTest.dependencies {
            implementation(ComposePlugin.DesktopDependencies.currentOs)
            implementation(libs.coroutines.test)
        }

        // Everything but Android draws with Skia.
        val skikoMain = create("skikoMain") { dependsOn(commonMain.get()) }
        jvmMain.get().dependsOn(skikoMain)
        iosMain.get().dependsOn(skikoMain)
        wasmJsMain.get().dependsOn(skikoMain)
    }
}

tasks.withType<Test>().configureEach {
    systemProperty("java.awt.headless", "true")
    systemProperty("kotlinx.coroutines.main.delay", "true")
}
