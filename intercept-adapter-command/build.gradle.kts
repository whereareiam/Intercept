plugins {
    alias(libs.plugins.attache)
    id("module-java")
}

dependencies {
    attache(libs.cloud.core)
    attache(libs.commandant)
    attache(libs.semantica.api)

    testImplementation(testFixtures(projects.interceptApi))
}
