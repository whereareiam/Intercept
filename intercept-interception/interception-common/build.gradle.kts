plugins {
    id("module-java")
}

dependencies {
    compileOnly(projects.interceptInterceptionApi)
    compileOnly(libs.semantica.api)

    testImplementation(projects.interceptInterceptionApi)
    testImplementation(testFixtures(projects.interceptApi))
    testImplementation(libs.semantica.api)
}
