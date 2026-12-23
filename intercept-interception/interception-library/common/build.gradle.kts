plugins {
    id("module-java")
}

dependencies {
    compileOnly(projects.interceptInterception.interceptionApi)

    testImplementation(projects.interceptInterception.interceptionApi)
    testImplementation(testFixtures(projects.interceptApi))
}
