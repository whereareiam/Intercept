plugins {
    id("module-assembly")
}

dependencies {
    implementation(projects.interceptInterceptionApi)
    implementation(projects.interceptInterceptionCommon)

    testImplementation(projects.interceptCommon)
    testImplementation(testFixtures(projects.interceptApi))
    testImplementation(libs.semantica.api)
}
