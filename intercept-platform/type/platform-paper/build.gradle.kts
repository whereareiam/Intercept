import me.whereareiam.attache.plugin.gradle.extension.AttacheExtension

plugins {
    id("module-host")
    id("packaging-platform-jar")
    alias(libs.plugins.attache)
}

platform {
    name.set("PAPER")
    descriptors.add("paper-plugin.yml")
}

dependencies {
    implementation(projects.libraryPacketevents)
    implementation(projects.interceptionLibraryCommon)
    implementation(projects.integrationPlaceholderapi)
    implementation(libs.attache.common)
    implementation(libs.attache.paper)

    compileOnly(projects.interceptInterceptionApi)
    compileOnly(projects.interceptAdapterPersistenceApi)
    compileOnly(projects.interceptAdapterReplicationApi)
    compileOnly(libs.paper)
    compileOnly(libs.packetevents.api)
    compileOnly(libs.cloud.core)
    compileOnly(libs.cloud.paper)
    compileOnly(libs.semantica.format.adventure.common)

    attache(libs.cloud.paper)
    attache(libs.semantica.format.adventure.v5)

    testImplementation(projects.interceptInterceptionApi)
    testImplementation(libs.paper)
    testImplementation(libs.packetevents.api)
    testImplementation(libs.semantica.format.adventure.common)
}

// Semantica's format of Adventure 5, which Paper runs, relocated like the semantica libraries of intercept-common.
extensions.configure<AttacheExtension>("attache") {
    library(libs.semantica.format.adventure.v5) {
        relocate("com{}fasterxml{}jackson", "me.whereareiam.intercept.library.jackson")
        relocate("org{}yaml{}snakeyaml", "me.whereareiam.intercept.library.snakeyaml")
    }
}

tasks.processResources {
    val properties = mapOf("version" to project.version.toString())
    inputs.properties(properties)
    filesMatching("paper-plugin.yml") {
        expand(properties)
    }
}
