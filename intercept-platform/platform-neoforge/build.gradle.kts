import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

plugins {
    id("module-neoforge")
    id("packaging-platform-jar")
}

description = "Intercept on NeoForge: a server-side mod for Minecraft 1.21.1"

platform {
    name.set("NEOFORGE")
    // A mod jar of its own; the bundle holds the plugins.
    bundled.set(false)
}

/**
 * The mod carries its libraries instead of loading them through Attache. Its private ones are shaded and relocated below
 * me.whereareiam.intercept.library, out of every other mod's way. Adventure and semantica's core and Adventure format
 * are nested jars instead (NeoForge's Jar-in-Jar): every mod that ships them shares one copy, so they share Adventure's
 * global translator and semantica's TextArgument, which Intercept's authority depends on.
 *
 * The database drivers are nested too. They keep their own packages, since SQLite's native library names its classes,
 * and Java refuses to start a server on which two modules hold one package: shaded, they would clash with every other mod
 * that brings the same driver.
 *
 * NeoForge loads only the highest version a mod nests, so the mod nests the Adventure 4 it compiles against and
 * semantica's format for it, and its platform configuration gives the catalog that format.
 */
val nested = listOf(
    libs.adventure.asProvider(),
    libs.adventure.key,
    libs.adventure.minimessage,
    libs.adventure.plain,
    libs.adventure.gson,
    libs.adventure.json,
    libs.adventure.commons,
    libs.examination.api,
    libs.examination.string,
    libs.option,
    // Adventure's module requires JetBrains' annotations at run time.
    libs.annotations,
    libs.semantica.api,
    libs.semantica.common,
    libs.semantica.syntax.icu,
    libs.semantica.format.common,
    libs.semantica.format.adventure.common,
    libs.semantica.format.adventure.v4,
    libs.icu4j,
    // Cloud for NeoForge is a mod of its own, with Cloud's core nested in it.
    libs.cloud.neoforge,
    libs.h2,
    libs.mariadb,
    libs.postgresql,
    libs.sqlite,
)

// The game brings these and pins them to its own versions; the libraries below ask for newer ones.
val gameLibraries = mapOf(
    "org.slf4j:slf4j-api" to "2.0.9",
    "com.google.code.gson:gson" to "2.10.1",
)

configurations.configureEach {
    resolutionStrategy.eachDependency {
        gameLibraries["${requested.group}:${requested.name}"]?.let { useVersion(it) }
    }
}

/**
 * What Shadow puts into the mod jar: Intercept's modules and its private libraries, without the game and NeoForge,
 * which the compile classpath also holds.
 */
val shade: Configuration = configurations.create("shade") {
    exclude(group = "net.kyori")
    exclude(group = "org.jspecify")
    exclude(group = "org.jetbrains")
    exclude(group = "com.ibm.icu")
    // Cloud for NeoForge carries its core and geantyref.
    exclude(group = "org.incendo")
    exclude(group = "io.leangen.geantyref")
    exclude(group = "com.google.code.gson")
    exclude(group = "org.slf4j")
    // Annotations only, which the game's libraries bring as well.
    exclude(group = "org.checkerframework")
    exclude(group = "com.google.errorprone")
    exclude(group = "com.google.j2objc")
    exclude(group = "com.google.code.findbugs")
    exclude(group = "me.whereareiam.semantica", module = "semantica-api")
    exclude(group = "me.whereareiam.semantica", module = "semantica-common")
    exclude(group = "me.whereareiam.semantica", module = "syntax-icu")
    exclude(group = "me.whereareiam.semantica", module = "format-common")
    exclude(group = "me.whereareiam.semantica", module = "format-adventure-common")
    exclude(group = "me.whereareiam.semantica", module = "format-adventure-v4")
}

dependencies {
    implementation(projects.interceptInterception.interceptionCommon)
    implementation(projects.interceptInterception.interceptionLibrary.libraryMixin)
    implementation(libs.bundles.persistence)
    implementation(libs.commandant)
    implementation(libs.configura)
    implementation(libs.configura.feature.comment)
    implementation(libs.guice)
    implementation(libs.jedis)
    implementation(libs.semantica.source.file)
    implementation(libs.semantica.source.http)

    compileOnly(projects.interceptAdapterPersistence.persistenceApi)
    compileOnly(projects.interceptInterception.interceptionApi)
    compileOnly(libs.adventure.gson) { exclude(group = "com.google.code.gson") }
    compileOnly(libs.cloud.core)
    compileOnly(libs.cloud.neoforge) { isTransitive = false }
    compileOnly(libs.semantica.format.adventure.common)

    shade(projects.interceptAdapterCommand)
    shade(projects.interceptAdapterPersistence)
    shade(projects.interceptAdapterReplication)
    shade(projects.interceptApi)
    shade(projects.interceptCommon)
    shade(projects.interceptInterception)
    shade(projects.interceptPlatform.platformCommon)
    shade(projects.interceptInterception.interceptionLibrary.libraryMixin)
    shade(libs.bundles.persistence)
    shade(libs.commandant)
    shade(libs.configura)
    shade(libs.configura.feature.comment)
    shade(libs.guice)
    shade(libs.jedis)
    shade(libs.semantica.source.file)
    shade(libs.semantica.source.http)

    for (library in nested) jarJar(library) { isTransitive = false }

    testImplementation(testFixtures(projects.interceptApi))
}

// NeoForge reads a mod's version as a number; a build named after none, such as "pr-28" in a pull request's checks,
// becomes 0.0.0-pr-28.
val modVersion = provider {
    val version = project.version.toString()
    if (version.first().isDigit()) version else "0.0.0-$version"
}

tasks.processResources {
    val version = modVersion
    inputs.property("version", version)
    filesMatching("META-INF/neoforge.mods.toml") {
        expand("version" to version.get())
    }
}

tasks.named<ShadowJar>("shadowJar") {
    from(tasks.named("jarJar"))

    configurations = listOf(shade)

    relocate("me.whereareiam.configura", "me.whereareiam.intercept.library.configura")
    relocate("me.whereareiam.semantica.source.file", "me.whereareiam.intercept.library.semantica.source.file")
    relocate("me.whereareiam.semantica.source.http", "me.whereareiam.intercept.library.semantica.source.http")
    relocate("me.whereareiam.commandant", "me.whereareiam.intercept.library.commandant")
    relocate("me.whereareiam.keystone", "me.whereareiam.intercept.library.keystone")
    relocate("org.json", "me.whereareiam.intercept.library.json")
    relocate("me.whereareiam.dialectica", "me.whereareiam.intercept.library.dialectica")
    relocate("me.whereareiam.strata", "me.whereareiam.intercept.library.strata")
    relocate("com.zaxxer.hikari", "me.whereareiam.intercept.library.hikari")
    relocate("redis.clients", "me.whereareiam.intercept.library.jedis")
    relocate("org.apache.commons.pool2", "me.whereareiam.intercept.library.pool2")
    relocate("org.aopalliance", "me.whereareiam.intercept.library.aopalliance")
    relocate("com.google.thirdparty", "me.whereareiam.intercept.library.guava.thirdparty")
    relocate("jakarta.inject", "me.whereareiam.intercept.library.inject")

    // The shaded modules carry the Attache descriptors Paper and Velocity load their libraries by. Here those
    // libraries are inside the jar already, and a server that runs Attache (another mod brings it) would read the
    // descriptors and load them a second time, or refuse them where another mod asks for the same library.
    exclude("META-INF/attache/**")
    // Commandant's texts stay out as well, since Intercept never sends them. The catalog reads every default text of the
    // jar and is asked before any other mod's own, so it would answer with these for the mods that do send them.
    exclude("META-INF/semantica/*/command/**")
    exclude("META-INF/maven/**", "META-INF/versions/*/module-info.class", "module-info.class", "META-INF/*.kotlin_module")
}

tasks.named<Jar>("jar") { archiveClassifier.set("plain") }

// NeoForgeInterceptTest reads the finished mod.
tasks.test {
    val mod = tasks.named<ShadowJar>("shadowJar").flatMap { it.archiveFile }
    inputs.file(mod).withPropertyName("mod").withPathSensitivity(PathSensitivity.NONE)
    jvmArgumentProviders.add { listOf("-Dintercept.test.mod=${mod.get().asFile}") }
}
