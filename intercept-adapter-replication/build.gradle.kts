plugins {
    id("module-assembly")
}

dependencies {
    implementation(projects.interceptAdapterReplication.replicationApi)
    implementation(projects.interceptAdapterReplication.replicationCommon)

    testImplementation(projects.interceptCommon)
    testImplementation(testFixtures(projects.interceptApi))
}
