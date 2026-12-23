plugins {
    `java-test-fixtures`
    id("module-java")
}

dependencies {
    compileOnly(projects.interceptInterception.interceptionApi)
    compileOnly(libs.packetevents.api)

    testFixturesCompileOnly(libs.annotations)
    testFixturesCompileOnly(libs.bundles.adventure)
    testFixturesCompileOnly(libs.mockito.core)
    testFixturesCompileOnly(libs.packetevents.api)

    testImplementation(projects.interceptInterception.interceptionApi)
    testImplementation(projects.interceptInterception.interceptionCommon)
    testImplementation(testFixtures(projects.interceptApi))
    testImplementation(libs.packetevents.api)
}
