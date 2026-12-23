plugins {
    id("module-neoforge")
}

neoForge {
    addModdingDependenciesTo(sourceSets.test.get())
}

tasks.test {
    // The game writes its log into the folder it runs in.
    workingDir = temporaryDir
}

dependencies {
    compileOnly(projects.interceptInterceptionApi)
    compileOnly(projects.interceptionLibraryCommon)
    // The game brings its own Gson.
    compileOnly(libs.adventure.gson) { exclude(group = "com.google.code.gson") }

    testImplementation(projects.interceptInterceptionApi)
    testImplementation(projects.interceptionLibraryCommon)
    testImplementation(testFixtures(projects.interceptApi))
    testImplementation(libs.adventure.gson) { exclude(group = "com.google.code.gson") }
}
