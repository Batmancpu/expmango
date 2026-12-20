pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositories {
        maven { url = uri(providers.gradleProperty("mangoRepo").get()) }
        google()
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/"); content { includeGroup("org.jetbrains.kotlinx") } }
        mavenCentral()
    }
}
rootProject.name = "MangoStandalone"
include(":app")
