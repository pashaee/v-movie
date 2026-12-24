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
// Kept on purpose: no build script requests a Java toolchain today, so the resolver is only used
// as a fallback when the daemon JVM pinned in gradle/gradle-daemon-jvm.properties
// (toolchainVersion=25) is missing on a developer machine. CI installs JDK 25 explicitly and the
// release workflow asserts that the CI JDK matches the daemon toolchain, so no JDK is downloaded
// during a CI build.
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

rootProject.name = "v-movie"
include(":app")
