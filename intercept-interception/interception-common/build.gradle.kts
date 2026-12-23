plugins {
    id("module-java")
}

dependencies {
    compileOnly(projects.interceptInterceptionApi)
    compileOnly(libs.semantica.api)

    testImplementation(projects.interceptInterceptionApi)
    testImplementation(libs.semantica.api)
}
