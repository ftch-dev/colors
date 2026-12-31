plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
}

dependencies {
    implementation(project(":colors"))
    implementation(project(":sample"))
    implementation(libs.compose.foundation)
    implementation(libs.coroutines.test)
}

// ./gradlew :pictures:draw --args=FOLDER
tasks.register<JavaExec>("draw") {
    description = "Draws the pictures of the README without opening a window."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "MainKt"
    jvmArgs("-Djava.awt.headless=true")
    workingDir = rootDir
}
