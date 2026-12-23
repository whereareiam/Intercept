import me.whereareiam.attache.plugin.gradle.extension.AttacheExtension
import me.whereareiam.toolkit.shipshape.rule.language.LanguageRules
import me.whereareiam.toolkit.versioning.extension.ToolkitVersioningExtension

plugins {
    alias(libs.plugins.attache)
    alias(libs.plugins.toolkit.shipshape)
    alias(libs.plugins.toolkit.versioning)
    alias(libs.plugins.toolkit.architecture)
    alias(libs.plugins.toolkit.distribution)
}

allprojects {
    version = rootProject.extensions
        .getByType(ToolkitVersioningExtension::class.java)
        .resolvedVersion()
        .get()
}

extensions.configure<AttacheExtension>("attache") {
    transitive.set(true)

    mavenLocal()
    repository("https://registry.whereareiam.me/maven/packages")
}

defaultTasks("pluginJars")

// Every module's Java and build files are held to the standard's general rules, a task per subject; `check` runs them.
shipshape {
    packageRoots.add("me.whereareiam.intercept")
    javaRelease = 25

    // Where whatever goes wrong must stay with the one thing it went wrong in.
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.intercept.RunningInstance",
        "What waits for Intercept is another plugin's code; its failure is logged so Intercept starts and the others are called")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.intercept.common.Intercept",
        "A part that throws while it stops is logged, so the parts started before it stop as well")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.intercept.common.message.RevisionPoll",
        "The executor never repeats a job that threw; the next poll may find the database up again")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.intercept.adapter.replication.TransportReplicationService",
        "A message whose handling throws is logged, or the transport's thread would end and with it all later messages")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.intercept.interception.common.outgoing.DefaultOutgoingMessages",
        "Translators of other plugins render here too; whatever one throws, the player gets the message as it was")
    exempt(LanguageRules.CATCHES_EVERYTHING, "me.whereareiam.intercept.platform.PlatformRuntime",
        "A server runs on without an Intercept that cannot start, whatever the reason")

    // Where other code reaches the running Intercept without being given it.
    exempt(LanguageRules.FORCED_STATIC, "me.whereareiam.intercept.RunningInstance.instance",
        "Other plugins ask the static methods of InterceptAPI for the running Intercept")
    exempt(LanguageRules.FORCED_STATIC, "me.whereareiam.intercept.RunningInstance.ready",
        "Other plugins ask the static methods of InterceptAPI to call them once Intercept is ready")
    exempt(LanguageRules.FORCED_STATIC, "me.whereareiam.intercept.interception.library.mixin.PacketTranslation.active",
        "The game runs the Mixins as its own code and cannot be given the running Intercept")
    exempt(LanguageRules.FORCED_STATIC, "me.whereareiam.intercept.platform.neoforge.NeoForgePlayers.active",
        "The game runs the Mixins as its own code and cannot be given the running Intercept")
}

tasks.register("pluginJars") {
    group = "build"
    description = "Builds the Paper and Velocity plugin jars, the bundle of both and the NeoForge mod."

    dependsOn(
        ":intercept-platform:platform-paper:shadowJar",
        ":intercept-platform:platform-velocity:shadowJar",
        ":intercept-platform:platform-neoforge:shadowJar",
        ":intercept-platform:platform-bundle:shadowJar"
    )
}

// Files a development build or a release ships; assembleDistribution writes them to build/distribution.
toolkitDistribution {
    file("BUNDLE", ":intercept-platform:platform-bundle", "shadowJar")
    file("PAPER", ":intercept-platform:platform-paper", "shadowJar")
    file("VELOCITY", ":intercept-platform:platform-velocity", "shadowJar")
    file("NEOFORGE", ":intercept-platform:platform-neoforge", "shadowJar")
}
