plugins {
    kotlin("jvm") version "2.4.21"
    kotlin("plugin.compose") version "2.4.21"
    id("org.jetbrains.compose") version "1.11.1"
}

dependencies {
    implementation(compose.desktop.currentOs)

    implementation("ftch.ftch:colors:1.0.0")
}

compose.desktop.application {
    mainClass = "dev.ftch.sample.MainKt"
    nativeDistributions.macOS.iconFile = file("icon.icns")
}
