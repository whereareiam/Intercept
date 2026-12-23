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
    compileOnly(projects.interceptInterception.interceptionApi)
    // The game brings its own Gson.
    compileOnly(libs.adventure.gson) { exclude(group = "com.google.code.gson") }

    testImplementation(projects.interceptInterception.interceptionApi)
    testImplementation(projects.interceptInterception.interceptionCommon)
    testImplementation(testFixtures(projects.interceptApi))
    testImplementation(libs.adventure.gson) { exclude(group = "com.google.code.gson") }
}
