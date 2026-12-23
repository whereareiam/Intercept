import me.whereareiam.attache.plugin.gradle.extension.AttacheExtension

plugins {
    id("module-host")
    id("packaging-platform-jar")
    alias(libs.plugins.attache)
}

platform {
    name.set("VELOCITY")
    descriptors.add("velocity-plugin.json")
}

dependencies {
    implementation(projects.libraryPacketevents)
    implementation(projects.interceptionLibraryCommon)
    implementation(libs.attache.common)
    implementation(libs.attache.velocity)

    compileOnly(projects.interceptInterceptionApi)
    compileOnly(libs.velocity)
    compileOnly(libs.packetevents.api)
    compileOnly(libs.cloud.core)
    compileOnly(libs.cloud.velocity)

    attache(libs.cloud.velocity)
    attache(libs.semantica.format.adventure.v5)

    testImplementation(projects.interceptInterceptionApi)
    testImplementation(libs.velocity)
}

// Semantica's format of Adventure 5, which Velocity runs, relocated like the semantica libraries of intercept-common.
extensions.configure<AttacheExtension>("attache") {
    library(libs.semantica.format.adventure.v5) {
        relocate("com{}fasterxml{}jackson", "me.whereareiam.intercept.library.jackson")
        relocate("org{}yaml{}snakeyaml", "me.whereareiam.intercept.library.snakeyaml")
    }
}

tasks.processResources {
    val properties = mapOf("version" to project.version.toString())
    inputs.properties(properties)
    filesMatching("velocity-plugin.json") {
        expand(properties)
    }
}
