---
title: Live tests
description: Run the scenarios on real Paper, Velocity and NeoForge servers.
---

`intercept-testing` starts the packaged plugin and mod on real servers through [Anvil](https://anvil.whereareiam.me)
and drives simulated players through them. Each scenario gets a fresh network of two instances on one platform,
sharing a PostgreSQL database and a Redis server in Docker containers, so the scenarios need Docker. Gradle downloads
Anvil 3 from the Maven registry, in the version `gradle/libs.versions.toml` names.

```bash
./gradlew :intercept-testing:anvil
```

Or one suite at a time:

```bash
./gradlew :intercept-testing:anvilInterceptionTest
./gradlew :intercept-testing:anvilLanguageTest
./gradlew :intercept-testing:anvilTranslationTest
./gradlew :intercept-testing:anvilPublishingTest
```

| Suite | What its scenarios show | Platforms |
| --- | --- | --- |
| `interception` | a marker in a system message shows the chosen language; a broadcast reaches each player in theirs; a kick shows its reason in the chosen language, also when the player is turned away before they enter the world; a refused login shows its reason in the chosen language, or else in the one the player's game had on their last visit; a published rule translates a plugin's plain text on the other server | all; before the world on Paper and NeoForge; rules on Paper |
| `language` | a language chosen on one instance applies on the other at once; a player who logs in twice keeps theirs; a player joins although the database cannot be reached | all |
| `translation` | a translatable component rendered as it is sent; a plugin with its own translator leaves the network's keys to Intercept and keeps its others; texts from remote bundles, at the default addresses and at addresses of other templates | NeoForge; Paper; Paper and NeoForge |
| `publishing` | a message published on one instance shown on the other; a plugin key linked in `translations/all/` shown in German on the other | all |

## What the servers start with

Every server has a flat world, and players see no further than two chunks. Paper lets a player in only once the chunks
around the spawn exist, and generating them in a normal world can take a machine with few processors longer than a login
may last. Minecraft 1.21.1 never finishes stopping while chunks are generated that a player has just left and entered
again, so a login should need few of them.

Velocity has no login limit. By default it refuses a login within three seconds of the last one from the same address,
and every simulated player has the same address.

On Paper and Velocity, Intercept downloads its libraries before it starts; the NeoForge mod carries them. Anvil keeps
the downloaded ones in `~/.anvil`, beside the servers, so only the first run on a machine needs the Maven repositories,
and a later one only for a library that changed.

On GitHub, `build-cache.yml` saves both after a push to `dev`, and the scenario jobs restore them.
`.github/actions/scenario-cache` lists the files that name the servers and libraries. A pull request that changes one of
them, such as the version catalog, starts without the libraries, and each of its jobs downloads them once per server.

Every instance has the probe, a plugin or mod as Intercept meets others (`src/probePaper`, `src/probeVelocity` and
`src/probeNeoForge`). Told to, it turns a player away while the server configures their game; on Velocity it bans them
instead, which the proxy itself cannot. On Paper it also has a semantica translator of its own, and reads players'
languages through Intercept's API. On NeoForge it nests SQLite's driver, as other mods do, so no server starts if
Intercept's jar holds the driver's classes itself.

## Writing a scenario

Put it in the package of the behaviour it shows and tag the class with that suite. `ScenarioSuitesTest`, which
`anvilTest` runs, fails when a scenario is in no suite or in two.

```java
@Tag("publishing")
class PublishedMessageTest {
	@Test
	@InterceptNetwork(platform = PAPER)
	void onPaper(ScenarioContext anvil) {
		aPublishedMessageReachesTheOtherInstance(anvil);
	}

	// onVelocity and onNeoForge the same way

	private static void aPublishedMessageReachesTheOtherInstance(ScenarioContext anvil) {
		Player onB = Player.join(anvil, "Alice", B);

		Administrator.on(anvil, A)
				.write(Path.of("translations", "en", "test.yml"), "news: \"Fresh news for {player}\"\n")
				.publish();

		Administrator admin = Administrator.on(anvil, B);
		onB.seesPublished("Fresh news for Alice", () -> admin.tell("Alice", "<lang key=test.news player=Alice>"));
	}
}
```

`@InterceptNetwork` takes the platform and `remote = STANDARD` or `remote = BY_HASH` to serve the remote bundles of
`fixture/Bundles` from a web server container, as a translations repository's CI writes them or by their hash, read
with `remote.manifest` and `remote.bundle` of their own. `Administrator.tell` sends a system message as a plugin without translations would; on
Velocity it comes from the Paper server behind the proxy, so it passes the proxy. The texts every network starts
with are in `fixture/Texts`.

`Player.join` waits until the player is in the world. `Player.logIn` only starts the login: follow it with `seesKick`
or `isSentAway` when the instance turns the player away, or with `enters` when the login takes long. The same name is
the same player, on another instance or once more on the same one. A player's game is in English unless `join` is given
another language, such as `de_de`.

A server runs a command after the work it already has, and Anvil does not wait for that. So follow every step with a
wait for what it does:

- `Player.sees` waits until the player's chat shows a text.
- `Administrator.publish` returns once the instance reports the revision published.
- `Player.seesPublished` is for a text the other instance published. An instance takes a publication up within
  seconds, and only what its players see tells when, so the message is sent again until it shows the text.

Scenarios run in parallel, two at most by default; set `intercept.scenarios.parallelism` in `gradle.properties`
to change it. A failed scenario keeps its network under `intercept-testing/build/anvil/`; each process's
`anvil-console.log` tells what it did. When a player saw none of Intercept's texts, look there first for whether
Intercept started, since a server runs on without it. `Failed to download library` means that the Maven repositories
did not deliver one of its libraries.
