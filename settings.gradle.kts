// Où Gradle va chercher les plugins et les bibliothèques.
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
    }
}
rootProject.name = "0-diapason-metronome"
include(":app")
