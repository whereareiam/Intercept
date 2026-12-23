plugins {
    id("module-neoforge")
}

dependencies {
    compileOnly(projects.interceptInterceptionApi)
    compileOnly(projects.interceptionLibraryCommon)
    // The game brings its own Gson.
    compileOnly(libs.adventure.gson) { exclude(group = "com.google.code.gson") }
}
