pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
// The app uses Tint from GitHub Packages (private), like any other app would. Build against the
// sources in tint/ instead with -PtintLocal. Reading the package needs a token with read:packages:
// CI's GITHUB_TOKEN, a gpr.key Gradle property, or the gh CLI's login
// (gh auth refresh -h github.com -s read:packages).
val tintLocal = providers.gradleProperty("tintLocal").isPresent
fun packagesToken(): String =
    providers.environmentVariable("GITHUB_TOKEN").orNull
        ?: providers.gradleProperty("gpr.key").orNull
        ?: runCatching { providers.exec { commandLine("gh", "auth", "token"); isIgnoreExitValue = true }.standardOutput.asText.get().trim() }.getOrDefault("")

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        if (!tintLocal) maven("https://maven.pkg.github.com/muthhukumar/tint") {
            name = "TintPackages"
            content { includeGroup("dev.tint") }
            credentials {
                username = providers.environmentVariable("GITHUB_ACTOR").orNull ?: "muthhukumar"
                password = packagesToken()
            }
        }
    }
}
rootProject.name = "tint-demo"
include(":tint", ":app")
