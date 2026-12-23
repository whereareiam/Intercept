// A module built against Paper or Velocity, whose releases on Adventure 5 run on Java 25.
plugins {
    id("module-java")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}
