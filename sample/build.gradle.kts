plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
}

dependencies {
    implementation(project(":colors"))
    implementation(libs.compose.foundation)
}

compose.desktop.application {
    mainClass = "MainKt"
}
