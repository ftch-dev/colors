plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
}

dependencies {
    implementation(project(":colors"))
    implementation(compose.desktop.currentOs)
}

compose.desktop.application {
    mainClass = "dev.ftch.sample.MainKt"
}
