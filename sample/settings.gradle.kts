pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()

        // ftch.dev packages
        maven("https://pkg.ftch.dev") {
            content {
                includeGroupAndSubgroups("ftch")
            }
        }
    }
}

rootProject.name = "sample"
