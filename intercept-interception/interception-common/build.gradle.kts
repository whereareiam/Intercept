plugins {
    id("module-java")
}

dependencies {
    compileOnly(projects.interceptInterception.interceptionApi)
    compileOnly(libs.semantica.api)

    testImplementation(projects.interceptInterception.interceptionApi)
    testImplementation(testFixtures(projects.interceptApi))
    testImplementation(libs.semantica.api)
}
