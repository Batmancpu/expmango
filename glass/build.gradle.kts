plugins {
    id("maven-publish")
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
    publishing { singleVariant("release") { withSourcesJar() } }
    defaultConfig { minSdk = 23 }
}
dependencies { testImplementation("junit:junit:4.13.2") }

group = "io.github.batmancpu.mangoglass"
version = providers.gradleProperty("mangoVersion").orElse("0.8.0").get()
afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
                artifactId = "glass"
                pom {
                    name.set("Mango Glass glass")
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
