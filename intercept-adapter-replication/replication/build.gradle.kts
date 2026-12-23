plugins {
    id("module-assembly")
}

dependencies {
    implementation(projects.interceptAdapterReplicationApi)
    implementation(projects.interceptAdapterReplicationCommon)

    testImplementation(projects.interceptCommon)
    testImplementation(testFixtures(projects.interceptApi))
}
