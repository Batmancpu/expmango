plugins {
    id("maven-publish")
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "io.github.batmancpu.mangoglass.compose"
    compileSdk = 35
    publishing { singleVariant("release") { withSourcesJar() } }
    defaultConfig { minSdk = 23 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}
dependencies {
    api(project(":glass"))
    api("androidx.compose.ui:ui:1.7.6")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.foundation:foundation:1.7.6")
    implementation("androidx.compose.runtime:runtime:1.7.6")
}

group = "io.github.batmancpu.mangoglass"
version = providers.gradleProperty("mangoVersion").orElse("0.8.0").get()
afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
                artifactId = "glass-compose"
                pom {
                    name.set("Mango Glass glass-compose")
                    description.set("Reusable Android glass rendering and interaction primitives")
                    licenses { license { name.set("MIT"); url.set("https://opensource.org/license/mit/") } }
                }
            }
        }
        repositories {
            maven {
                name = "Mango"
                url = uri(providers.gradleProperty("mangoRepo").orElse(rootProject.layout.buildDirectory.dir("maven").get().asFile.absolutePath).get())
            }
        }
    }
}
