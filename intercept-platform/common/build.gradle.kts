plugins {
    id("module-assembly")
}

dependencies {
    compileOnly(projects.interceptAdapterCommand)
    compileOnly(projects.interceptAdapterPersistence)
    compileOnly(projects.interceptAdapterReplication)
    compileOnly(projects.interceptCommon)
    compileOnly(projects.interceptInterception)
    compileOnly(libs.attache.common)
    compileOnly(libs.bundles.semantica)
    compileOnly(libs.cloud.core)
    // Semantica's Adventure formats: a platform picks the one of the Adventure it runs.
    compileOnly(libs.semantica.format.adventure.v4)
    compileOnly(libs.semantica.format.adventure.v5)
    compileOnly(libs.slf4j)

    testImplementation(projects.interceptAdapterCommand)
    testImplementation(projects.interceptAdapterPersistence)
    testImplementation(projects.interceptAdapterReplication)
    testImplementation(projects.interceptCommon)
    testImplementation(projects.interceptInterception)
    testImplementation(libs.bundles.semantica)
    testImplementation(libs.cloud.core)
    testImplementation(libs.semantica.format.adventure.v5)

    testRuntimeOnly(libs.bundles.persistence)
    testRuntimeOnly(libs.commandant)
    testRuntimeOnly(libs.sqlite)
}
