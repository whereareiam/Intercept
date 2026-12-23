import me.whereareiam.attache.plugin.gradle.extension.AttacheExtension

plugins {
    alias(libs.plugins.attache)
    id("module-java")
}

dependencies {
    compileOnly(projects.interceptAdapterReplication.replicationApi)

    testImplementation(projects.interceptAdapterReplication.replicationApi)
    testImplementation(libs.testcontainers.junit)
    testImplementation(libs.testcontainers.redis)
}

// Loaded only when replication is enabled.
extensions.configure<AttacheExtension>("attache") {
    group("redis") {
        library(libs.jedis)
    }
}
