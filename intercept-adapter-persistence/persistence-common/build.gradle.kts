import me.whereareiam.attache.plugin.gradle.extension.AttacheExtension

plugins {
    alias(libs.plugins.attache)
    id("module-java")
}

dependencies {
    attache(libs.dialectica.adapter.jdbi)
    attache(libs.dialectica.bundle)
    attache(libs.hikaricp)
    attache(libs.jdbi.core)
    attache(libs.strata)
    attache(libs.strata.adapter.database)
    attache(libs.strata.adapter.database.dialectica)
    attache(libs.strata.adapter.database.jdbi)

    compileOnly(projects.interceptAdapterPersistenceApi)

    // Writes the typed columns of the entities, such as LanguageEntityColumns.
    annotationProcessor(libs.dialectica.processor)

    testImplementation(projects.interceptAdapterPersistenceApi)
    testImplementation(libs.testcontainers.junit)
    testImplementation(libs.testcontainers.mariadb)
    testImplementation(libs.testcontainers.postgresql)
}

extensions.configure<AttacheExtension>("attache") {
    // Intercept's classes are compiled against the relocated Jdbi. Jdbi is built on a newer geantyref than Paper and
    // Velocity carry, and theirs would win under its own name, so Jdbi and Cloud share a copy of their own.
    relocate("org{}jdbi", "me.whereareiam.intercept.library.jdbi")
    relocate("io{}leangen{}geantyref", "me.whereareiam.intercept.library.geantyref")

    // One group per DatabaseType, named in lower case: only the configured database's driver is downloaded.
    group("h2") {
        library(libs.h2)
    }

    group("mysql") {
        library(libs.mariadb)
    }

    group("postgres") {
        library(libs.postgresql)
    }

    group("sqlite") {
        library(libs.sqlite)
    }
}
