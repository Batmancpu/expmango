pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositories {
        google()
        // Google-hosted Maven Central mirror for Kotlin coroutine artifacts.
        maven {
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
            content { includeGroup("org.jetbrains.kotlinx") }
        }
        mavenCentral()
    }
}
rootProject.name = "MangoGlass"
include(":glass")
include(":demo")
include(":glass-compose")
