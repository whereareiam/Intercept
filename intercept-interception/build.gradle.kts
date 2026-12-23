plugins {
    id("module-assembly")
}

dependencies {
    implementation(projects.interceptInterception.interceptionApi)
    implementation(projects.interceptInterception.interceptionCommon)

    testImplementation(projects.interceptCommon)
    testImplementation(testFixtures(projects.interceptApi))
    testImplementation(libs.semantica.api)
}
