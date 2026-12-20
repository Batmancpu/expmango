plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "io.github.batmancpu.mangosample"
    compileSdk = 35
    defaultConfig {
        applicationId = "io.github.batmancpu.mangosample"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    val mangoVersion = providers.gradleProperty("mangoVersion").orElse("0.8.0").get()
    implementation("io.github.batmancpu.mangoglass:glass-compose:$" + "{mangoVersion}")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.foundation:foundation:1.7.6")
    testImplementation("junit:junit:4.13.2")
}
