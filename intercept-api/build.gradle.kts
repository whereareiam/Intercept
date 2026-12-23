plugins {
    id("module-api")
}

toolkitPublish {
    artifactId.set("api")
}

dependencies {
    // Only Intercept's own modules render messages, so a plugin that compiles against the API needs no Semantica.
    compileOnly(libs.semantica.api)
}
