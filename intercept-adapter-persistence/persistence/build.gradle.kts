plugins {
    id("module-assembly")
}

dependencies {
    implementation(projects.interceptAdapterPersistenceApi)
    implementation(projects.interceptAdapterPersistenceCommon)
}
