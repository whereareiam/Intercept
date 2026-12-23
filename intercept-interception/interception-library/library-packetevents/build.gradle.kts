plugins {
    `java-test-fixtures`
    id("module-java")
}

dependencies {
    compileOnly(projects.interceptInterceptionApi)
    compileOnly(projects.interceptionLibraryCommon)
    compileOnly(libs.packetevents.api)

    testFixturesCompileOnly(libs.annotations)
    testFixturesCompileOnly(libs.bundles.adventure)
    testFixturesCompileOnly(libs.mockito.core)
    testFixturesCompileOnly(libs.packetevents.api)

    testImplementation(projects.interceptInterceptionApi)
    testImplementation(projects.interceptionLibraryCommon)
    testImplementation(testFixtures(projects.interceptApi))
    testImplementation(libs.packetevents.api)
}
