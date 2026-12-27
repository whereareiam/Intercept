plugins {
    alias(libs.plugins.attache)
    id("module-java")
}

dependencies {
    attache(libs.cloud.core)
    attache(libs.commandant)
    attache(libs.semantica.api)
    attache(libs.semantica.common)
    attache(libs.semantica.source.file)

    // What the commands answer, declared in InterceptMessages: its implementation and its English
    // (META-INF/semantica/en/intercept.json) are written when it compiles.
    annotationProcessor(libs.semantica.processor)

    testImplementation(testFixtures(projects.interceptApi))
}

tasks.compileJava {
    // The processor reads a text's arguments by the names of the method's parameters. An incremental build hands it the
    // interfaces it does not recompile as class files, and only -parameters keeps the names there. Styled, it fails a
    // text that names a colour or breaks the rules of the named styles.
    options.compilerArgs.addAll(listOf("-parameters", "-Asemantica.styled=true"))
}
