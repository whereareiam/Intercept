plugins {
    id("module-host")
}

dependencies {
    compileOnly(libs.paper)
    compileOnly(libs.placeholderapi)

    testImplementation(testFixtures(projects.interceptApi))
    testImplementation(libs.paper)
    testImplementation(libs.placeholderapi)
}
