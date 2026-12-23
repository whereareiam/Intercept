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

## Run the tests

Run the unit tests with `./gradlew test`. Tests tagged `integration` start containers and run in
`./gradlew integrationTest`.

A test takes Intercept's own contracts from the test fixtures of `intercept-api`: `InMemoryLanguageService` for
players' languages, `RecordingMessageService` for the messages in use, and the like. Mockito stands in for the server
and for libraries only.

## Check the code

```bash
./gradlew :check
```

It holds the sources and the build files to the rules of the Shipshape and Architecture plugins of
[Toolkit](https://github.com/whereareiam/toolkit): how code is laid out, how long a method may be, what a package may
hold, which module may depend on which. Each subject is a task of its own, such as `verifyFormat` or
`verifyArchitecture`, and a finding names its place and what the rule asks for. Every pull request runs them all.

Run Gradle itself on JDK 25: some rules read the sources with its parser, and an older one cannot read those of Paper
and Velocity. The checks then skip these rules, and call the exemptions from them unused.

Change the code a finding names. The root `build.gradle.kts` exempts a place only where the rule cannot hold, such as
one that must catch whatever another plugin throws, and states the reason.
