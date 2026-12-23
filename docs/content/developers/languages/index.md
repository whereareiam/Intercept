---
title: Reading players' languages
description: Ask the running Intercept which language a player sees, on Paper, Velocity and NeoForge.
---

Intercept knows the language each player sees: the one they chose for the whole network, or else the one of their
game. Another plugin or mod reads it through `InterceptAPI`, the same way on Paper, Velocity and NeoForge, for example
to render its own texts in it.

## Add the dependency

Intercept's API, `me.whereareiam.intercept:api`, is published to the
[public Maven registry](https://registry.whereareiam.me/maven/packages). Compile against it and leave it out of your
jar: Intercept carries its API under the same names on every platform, so a relocated copy in your jar would never
meet the running Intercept.

```kotlin
repositories {
    maven("https://registry.whereareiam.me/maven/packages")
}

dependencies {
    compileOnly("me.whereareiam.intercept:api:1.0.0")
}
```

If your plugin shades its dependencies, keep `me.whereareiam.intercept` out of its relocations.

On Paper, declare Intercept as a dependency so your plugin sees its classes: `softdepend: [Intercept]` in
`plugin.yml`, or an entry under `dependencies.server` with `join-classpath: true` in `paper-plugin.yml`. Velocity and
NeoForge share the classes of every plugin and mod.

## Get the API

Intercept registers its API as it starts, before it intercepts messages and handles players, and removes it when
it stops.

```java
import me.whereareiam.intercept.InterceptAPI;

Locale language = InterceptAPI.find()
        .map(intercept -> intercept.languages().effective(player.getUniqueId()))
        .orElse(clientLocale);
```

- `InterceptAPI.find()` returns the API, or empty when Intercept is not running; use it when Intercept is optional.
- `InterceptAPI.get()` returns the API and throws when Intercept is not running.
- `InterceptAPI.whenReady(intercept -> ...)` runs once Intercept is ready, as it begins handling players, or at once
  when it already is; use it when your plugin may start before Intercept.

Pass the `InterceptAPI` to the classes that need it instead of calling the static methods everywhere, so they can be
given a mock in tests.

## Read a player's language

`languages()` returns the `LanguageService`:

| Method | Returns |
| --- | --- |
| `chosen(uniqueId)` | the language the player chose, or empty when they follow their client |
| `effective(uniqueId)` | the language the player sees: their choice, or else the one their client reported last, on this visit or an earlier one, or else the default language; a client's language that cannot be read counts as none |
| `defaultLanguage()` | the language of texts that have none in the player's, as the admin configured it |
| `available()` | the languages players may choose, as the admin configured them |

A choice is the same on every server of the network: Intercept replicates it, so a player keeps their language when
they switch servers.

Intercept reads a player's languages while they log in and keeps them until their connection has ended, so you can ask
for them when they join and when they quit. For anyone else, such as a player on another server, `chosen` returns empty
and `effective` the default language.
