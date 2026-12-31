plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose)
    `maven-publish`
}

// Published as dev.tint:tint. The version is `tint` in gradle/libs.versions.toml (CI can override it
// with -PtintVersion). See .github/workflows/release-apk.yml, job "tint".
group = "dev.tint"
version = providers.gradleProperty("tintVersion").getOrElse(libs.versions.tint.get())

android {
    namespace = "dev.tint"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    defaultConfig { minSdk = 26 }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_25
        targetCompatibility = JavaVersion.VERSION_25
    }
    publishing {
        singleVariant("release") { withSourcesJar() }
    }
}

publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = "dev.tint"
            artifactId = "tint"
            version = project.version.toString()
            afterEvaluate { from(components["release"]) }
            pom {
                name.set("Tint")
                description.set("A mobile design system for Compose: tokens, theme and components, with no Material.")
                url.set("https://github.com/muthhukumar/tint")
                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                }
                developers {
                    developer {
                        id.set("muthhukumar")
                        name.set("Muthukumar")
                    }
                }
                scm {
                    connection.set("scm:git:https://github.com/muthhukumar/tint.git")
                    developerConnection.set("scm:git:ssh://git@github.com/muthhukumar/tint.git")
                    url.set("https://github.com/muthhukumar/tint")
                }
            }
        }
    }
    repositories {
        maven("https://maven.pkg.github.com/muthhukumar/tint") {
            name = "GitHubPackages"
            credentials {
                username = System.getenv("GITHUB_ACTOR")
                password = System.getenv("GITHUB_TOKEN")
            }
        }
    }
}

dependencies {
    api(platform(libs.compose.bom))
    api(libs.compose.ui)
    api(libs.compose.foundation)
    api(libs.compose.animation)
    api(libs.activity.compose)
    api(libs.compose.ui.tooling.preview)
    constraints {
        api(libs.navigationevent) { because("before 1.2.0 a back swipe crashes the app when the sheet or menu it closes is already gone") }
    }
    debugImplementation(libs.compose.ui.tooling)
    testImplementation(libs.junit)
}
