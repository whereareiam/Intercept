import me.whereareiam.attache.plugin.gradle.extension.AttacheExtension

plugins {
    alias(libs.plugins.attache)
    id("module-java")
}

dependencies {
    attache(libs.bundles.persistence)

    compileOnly(projects.interceptAdapterPersistence.persistenceApi)

    // Writes the typed columns of the entities, such as LanguageEntityColumns.
    annotationProcessor(libs.dialectica.processor)

    testImplementation(projects.interceptAdapterPersistence.persistenceApi)
    // Trusts the test servers' certificate before the first test runs.
    testImplementation(libs.junit.platform)
    testImplementation(libs.testcontainers.junit)
    testImplementation(libs.testcontainers.mariadb)
    testImplementation(libs.testcontainers.mysql)
    testImplementation(libs.testcontainers.postgresql)

    // Testcontainers waits for a MySQL server through MySQL's own driver; Intercept uses MariaDB's.
    testRuntimeOnly(libs.mysql)
}

extensions.configure<AttacheExtension>("attache") {
    // Intercept's classes are compiled against the relocated Jdbi. Jdbi is built on a newer geantyref than Paper and
    // Velocity carry, and theirs would win under its own name, so Jdbi and Cloud share a copy of their own.
    relocate("org{}jdbi", "me.whereareiam.intercept.library.jdbi")
    relocate("io{}leangen{}geantyref", "me.whereareiam.intercept.library.geantyref")

    // One group per DatabaseType, which DataSourceFactory names: only the configured database's driver is downloaded.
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
