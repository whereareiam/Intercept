rootProject.name = "build-logic"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        // As in Intercept's own settings, only the registry is asked for the artifacts of me.whereareiam.
        exclusiveContent {
            forRepository { maven("https://registry.whereareiam.me/maven/packages") }
            filter { includeGroupAndSubgroups("me.whereareiam") }
        }

        gradlePluginPortal()
        mavenCentral()
    }

    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}
