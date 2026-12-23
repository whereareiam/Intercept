import me.whereareiam.attache.plugin.gradle.extension.AttacheExtension

plugins {
    alias(libs.plugins.attache)
    id("module-java")
}

dependencies {
    attache(libs.configura)
    attache(libs.configura.feature.comment)
    attache(libs.guice)
    attache(libs.semantica.api)
    attache(libs.semantica.common)
    attache(libs.semantica.source.file)
    attache(libs.semantica.source.http)
    attache(libs.semantica.syntax.icu)

    compileOnly(libs.semantica.format.adventure.common)

    // The catalog takes semantica's Adventure format from its platform; the tests use the one of Paper and Velocity.
    testImplementation(projects.interceptPlatform.platformCommon)
    testImplementation(testFixtures(projects.interceptApi))
    testImplementation(libs.semantica.format.adventure.v5)
}

// Intercept's classes are compiled against the relocated names; Attache relocates the downloaded jars to match.
extensions.configure<AttacheExtension>("attache") {
    // Every library that reaches Jackson or SnakeYAML, whichever module declares it, uses the ones of Configura.
    relocate("com{}fasterxml{}jackson", "me.whereareiam.intercept.library.jackson")
    relocate("org{}yaml{}snakeyaml", "me.whereareiam.intercept.library.snakeyaml")

    // Only Guice uses this Guava: what Cloud takes from Paper's or Velocity's keeps its name.
    library(libs.guice) {
        relocate("com{}google{}common", "me.whereareiam.intercept.library.guava")
        relocate("com{}google{}inject", "me.whereareiam.intercept.library.guice")
    }
}
