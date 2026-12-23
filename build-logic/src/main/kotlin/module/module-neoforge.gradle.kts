plugins {
    id("net.neoforged.moddev")
    id("module-java")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

fun version(name: String): String = libs.findVersion(name).get().requiredVersion

// A module built against NeoForge, and with it the game.
neoForge {
    version = version("neoforge")
}

// It compiles against and runs on Adventure 4, whichever Adventure the catalog names: adventure-platform-neoforge, which
// other mods nest, runs on Adventure 4 only, and NeoForge loads one Adventure for all of them.
configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "net.kyori" && requested.name.startsWith("adventure")) useVersion(version("adventure-neoforge"))
    }
}
