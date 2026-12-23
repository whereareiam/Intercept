rootProject.name = "Intercept"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")

    repositories {
        // Only these two have the artifacts of me.whereareiam, so no other repository is asked for them: Maven Central,
        // and with it the Plugin Portal, at times refuses a CI machine, and Gradle ends its search at one that does.
        exclusiveContent {
            forRepositories(mavenLocal(), maven("https://registry.whereareiam.me/maven/packages"))
            filter { includeGroupAndSubgroups("me.whereareiam") }
        }

        gradlePluginPortal()
        mavenCentral()
        maven("https://maven.neoforged.net/releases")
    }
}

plugins {
    id("net.neoforged.moddev.repositories") version "2.0.151"
    // Every folder with a build file is a module, named after its path.
    id("me.whereareiam.toolkit.project-discovery") version "0.5.0-dev.32+b66b460"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)

    repositories {
        exclusiveContent {
            forRepositories(mavenLocal(), maven("https://registry.whereareiam.me/maven/packages"))
            filter { includeGroupAndSubgroups("me.whereareiam") }
        }

        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://repo.codemc.io/repository/maven-releases/")
        maven("https://repo.extendedclip.com/releases/")
        maven("https://maven.neoforged.net/releases")
    }
}
