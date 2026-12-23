plugins {
    `kotlin-dsl`
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(libs.lombok.plugin)
    implementation(libs.moddev)
    implementation(libs.shadow)
    implementation(libs.toolkit.architecture)
    implementation(libs.toolkit.publish.maven)
}
