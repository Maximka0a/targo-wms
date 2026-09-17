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
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Targo WMS"
include(":app")
include(":core:scanner-api")
include(":core:scanner-hw")
include(":core:scanner-camerax")
include(":core:database")
include(":core:domain")
include(":core:data")
include(":core:network")
include(":core:sync")
include(":feature:documents")
include(":feature:receiving")
include(":feature:inventory")
include(":core:feedback-api")
include(":core:feedback-impl")
 