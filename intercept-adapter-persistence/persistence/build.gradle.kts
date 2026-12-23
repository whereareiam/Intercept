plugins {
    id("module-assembly")
}

dependencies {
    implementation(projects.interceptAdapterPersistenceApi)
    implementation(projects.interceptAdapterPersistenceCommon)

    testImplementation(projects.interceptCommon)
    testImplementation(testFixtures(projects.interceptApi))

    testRuntimeOnly(libs.bundles.persistence)
    testRuntimeOnly(libs.sqlite)
}
