plugins {
    id("module-assembly")
}

dependencies {
    implementation(projects.interceptAdapterReplicationApi)
    implementation(projects.interceptAdapterReplicationCommon)
}
