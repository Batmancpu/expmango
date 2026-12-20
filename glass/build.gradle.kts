plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "io.github.batmancpu.mangoglass"
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    compileSdk = 35
    defaultConfig { minSdk = 23 }
}
dependencies { testImplementation("junit:junit:4.13.2") }
