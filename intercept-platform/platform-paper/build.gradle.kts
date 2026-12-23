plugins {
    alias(libs.plugins.attache)
    id("module-host")
    id("packaging-platform-jar")
}

platform {
    name.set("PAPER")
    descriptors.add("paper-plugin.yml")
}

dependencies {
    attache(libs.cloud.paper)
    // Semantica's format of Adventure 5, which Paper runs.
    attache(libs.semantica.format.adventure.v5)

    implementation(projects.interceptIntegration.integrationPlaceholderapi)
    implementation(projects.interceptInterception.interceptionLibrary.common)
    implementation(projects.interceptInterception.interceptionLibrary.libraryPacketevents)
    implementation(libs.attache.common)
    implementation(libs.attache.paper)

    compileOnly(projects.interceptAdapterPersistence.persistenceApi)
    compileOnly(projects.interceptAdapterReplication.replicationApi)
    compileOnly(projects.interceptInterception.interceptionApi)
    compileOnly(libs.cloud.core)
    compileOnly(libs.packetevents.api)
    compileOnly(libs.paper)
    compileOnly(libs.semantica.format.adventure.common)

    testImplementation(projects.interceptInterception.interceptionApi)
    testImplementation(testFixtures(projects.interceptApi))
    testImplementation(testFixtures(projects.interceptInterception.interceptionLibrary.libraryPacketevents))
    testImplementation(libs.packetevents.api)
    testImplementation(libs.paper)
    testImplementation(libs.semantica.format.adventure.common)
}

tasks.processResources {
    val properties = mapOf("version" to project.version.toString())
    inputs.properties(properties)
    filesMatching("paper-plugin.yml") {
        expand(properties)
    }
}
