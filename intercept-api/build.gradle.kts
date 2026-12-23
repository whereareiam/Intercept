plugins {
    `java-test-fixtures`
    id("module-api")
}

toolkitPublish {
    artifactId.set("api")
}

// The fakes of the contracts are for the tests of Intercept's own modules.
components.named<AdhocComponentWithVariants>("java") {
    listOf("testFixturesApiElements", "testFixturesRuntimeElements").forEach { elements ->
        withVariantsFromConfiguration(configurations[elements]) { skip() }
    }
}

dependencies {
    // Only Intercept's own modules render messages, so a plugin that compiles against the API needs no Semantica.
    compileOnly(libs.semantica.api)

    testFixturesCompileOnly(libs.annotations)
    testFixturesCompileOnly(libs.bundles.adventure)
    testFixturesCompileOnly(libs.configura)
    testFixturesCompileOnly(libs.configura.feature.comment)
    testFixturesCompileOnly(libs.guice)
    testFixturesCompileOnly(libs.semantica.api)
}
