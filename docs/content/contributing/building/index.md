---
title: Building
description: Build the plugin jars and the NeoForge mod.
---

You need JDK 21 and JDK 25; Gradle finds them in the usual places. Paper and Velocity are built on Java 25,
everything else on Java 21.

```bash
./gradlew pluginJars
```

`build/libs/` then holds `Intercept-<version>-PAPER.jar`, `-VELOCITY.jar`, `-BUNDLE.jar` (Paper and Velocity in
one) and `-NEOFORGE.jar`. `./gradlew assembleDistribution` collects them in `build/distribution/` under their release
names.

Gradle downloads every library. To try a change of one of them, publish it with `./gradlew publishToMavenLocal` and name
its version in `gradle/libs.versions.toml`: Gradle looks in your local Maven repository first.

Run the unit tests with `./gradlew test`. Tests tagged `integration` start containers and run in
`./gradlew integrationTest`.
