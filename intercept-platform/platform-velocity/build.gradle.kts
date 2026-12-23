plugins {
    alias(libs.plugins.attache)
    id("module-host")
    id("packaging-platform-jar")
}

platform {
    name.set("VELOCITY")
    descriptors.add("velocity-plugin.json")
}

dependencies {
    attache(libs.cloud.velocity)
    // Semantica's format of Adventure 5, which Velocity runs.
    attache(libs.semantica.format.adventure.v5)

    implementation(projects.interceptInterception.interceptionLibrary.common)
    implementation(projects.interceptInterception.interceptionLibrary.libraryPacketevents)
    implementation(libs.attache.common)
    implementation(libs.attache.velocity)

    compileOnly(projects.interceptInterception.interceptionApi)
    compileOnly(libs.cloud.core)
    compileOnly(libs.packetevents.api)
    compileOnly(libs.velocity)

    testImplementation(projects.interceptInterception.interceptionApi)
    testImplementation(testFixtures(projects.interceptApi))
    testImplementation(libs.velocity)
}

tasks.processResources {
    val properties = mapOf("version" to project.version.toString())
    inputs.properties(properties)
    filesMatching("velocity-plugin.json") {
        expand(properties)
    }
}
