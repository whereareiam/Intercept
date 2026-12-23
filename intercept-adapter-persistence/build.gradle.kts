plugins {
    id("module-assembly")
}

dependencies {
    implementation(projects.interceptAdapterPersistence.persistenceApi)
    implementation(projects.interceptAdapterPersistence.persistenceCommon)

    testImplementation(projects.interceptCommon)
    testImplementation(testFixtures(projects.interceptApi))

    testRuntimeOnly(libs.bundles.persistence)
    testRuntimeOnly(libs.sqlite)
}
