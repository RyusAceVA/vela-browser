pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "vela-browser"

include(":app")
include(":expressive-tokens")
include(":expressive-theme")
include(":expressive-motion")
include(":expressive-haptics")
include(":expressive-components")

val expressiveAndroidDir = file("vendor/expressive-kit")
project(":expressive-tokens").projectDir = file("$expressiveAndroidDir/expressive-tokens")
project(":expressive-theme").projectDir = file("$expressiveAndroidDir/expressive-theme")
project(":expressive-motion").projectDir = file("$expressiveAndroidDir/expressive-motion")
project(":expressive-haptics").projectDir = file("$expressiveAndroidDir/expressive-haptics")
project(":expressive-components").projectDir = file("$expressiveAndroidDir/expressive-components")
