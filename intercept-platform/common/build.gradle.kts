plugins {
    id("module-assembly")
}

dependencies {
    compileOnly(projects.interceptCommon)
    compileOnly(projects.interceptInterception)
    compileOnly(projects.interceptAdapterCommand)
    compileOnly(projects.interceptAdapterPersistence)
    compileOnly(projects.interceptAdapterReplication)
    compileOnly(libs.cloud.core)
    compileOnly(libs.bundles.semantica)
    // Semantica's Adventure formats: a platform picks the one of the Adventure it runs.
    compileOnly(libs.semantica.format.adventure.v4)
    compileOnly(libs.semantica.format.adventure.v5)
    compileOnly(libs.attache.common)
    compileOnly(libs.slf4j)
}
