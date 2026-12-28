---
title: Architecture
description: Intercept's modules, what each owns and which way they depend.
---

```text
intercept-api                     contracts several families share: languages, the catalog, shared messages,
                                  their stores, replication, lifecycle
intercept-common                  the catalog (one Semantica), shared messages and their folders, languages
intercept-interception            wiring
  interception-api                Surface, the interceptor, what a packet library works with, interception.yml
  interception-common             markers, rules, and outgoing messages translated once per language
  interception-library/
    library-packetevents          Paper and Velocity
    library-mixin                 NeoForge: a Mixin on the game's own packet sending
intercept-adapter-command         /language and /intercept, through Cloud and Commandant
intercept-adapter-persistence     the database: Dialectica entities, Strata schema, Jdbi
intercept-adapter-replication     Redis
intercept-integration/
  integration-placeholderapi      %intercept_language%
intercept-platform/
  platform-common                 what a platform provides, and Intercept's start and stop with its server
  platform-paper
  platform-velocity
  platform-neoforge
  platform-bundle                 Paper and Velocity in one jar
intercept-testing                 Anvil scenarios
```

Every folder with a build file is a module, named after its path: `intercept-interception/interception-api` is
`:intercept-interception:interception-api`. A family's own folder, such as `intercept-interception`, is its wiring and the
module others depend on; its `-api` holds contracts and its `-common` the logic.

## Starting and stopping

Every part of Intercept that starts and stops with it is a `RuntimeLifecycle`, bound in its family's configuration
module and started in the phases of `StartupPhase`, in this order:

| Phase | What starts |
| --- | --- |
| `CONFIGURATION` | `settings.yml`, `interception.yml`, `persistence.yml`, `replication.yml` and `commands.yml` are read |
| `PERSISTENCE` | the database, and the connection to the other instances |
| `CATALOG` | the catalog, registered as the authority in Adventure's global translator |
| `RUNTIME` | the shared messages and their folders, players' languages, Intercept's API for other plugins |
| `INTERCEPTION` | the packet library that hands Intercept the messages on their way to players, and on Velocity the events that refuse a login |
| `INTEGRATIONS` | PlaceholderAPI |
| `CONNECTIONS` | players joining and leaving, the commands; the API reports Intercept ready |

Within a phase, lifecycles start in the order they were bound. When one fails, the ones started before it, and the
failed one, stop in reverse, and the server runs on without Intercept: `PlatformRuntime` logs why, and Paper disables
the plugin. Building a lifecycle does no I/O: a file is read through its provider, which reads it in `CONFIGURATION` and
refuses to be read earlier, so a part injects the provider and reads the values when it starts.

## The catalog

One Semantica per instance, with four layers, lowest first: Intercept's own texts from the jar, the remote
bundles over HTTP, the shared layer from the database, and `translations/local/` (`CatalogLayers`). Its translator is
registered in Adventure's global translator as semantica's authority: every other semantica translator yields the keys
the authority has, because Adventure keeps its translators in an unordered set.

Intercept's own texts are what its commands answer. `InterceptMessages`, in `intercept-adapter-command`, declares each
with its English; semantica's processor writes them into the jar as `META-INF/semantica/en/intercept.json`, and the
module binds them as a layer.

The catalog renders, checks markup and registers its authority through `AdventureFormat`, semantica's format of the
Adventure the platform runs. A server loads one Adventure, so each platform's configuration picks the format:
`AdventureV5Format` on Paper and Velocity, `AdventureV4Format` on NeoForge (both in `intercept-platform/platform-common`).

## Publishing

`translations/` and `translations/rules/` are a working copy of the shared layer; `.cache/shared/` holds the same revision untouched.
`/intercept publish` sends the difference to the database in one transaction that raises the revision, then
replicates the revision. Every instance loads a newer revision when Redis announces it or polling finds it, writes
it to both copies and keeps unpublished edits on top.

## Languages on each platform

A player sees the language they chose, or else the one their client reported last, or else the network's default
(`LanguageService.effective`). Each platform applies the choice and tells `LanguageService` what the client reports:

| Platform | How a choice applies | Where the client reports its language |
| --- | --- | --- |
| Paper | `ClientLocales` rewrites the locale in the packets of the client's settings, and replays them when the choice changes | the same packets |
| Velocity | the player's effective locale | `PlayerSettingsChangedEvent` |
| NeoForge | the Mixin on the game's packet sending renders every message in the chosen language | `ClientInformationMixin` while the game configures the client, `ClientInformationUpdatedEvent` in the world |

A client can report a code that is no language, such as one a modified client made up. Paper and NeoForge then report
`Locale.ROOT`, which counts as no language: the player sees the network's default until they choose one.

A client reports its language as the configuration starts, which is after the login. So the last one is stored beside
the choice, and is known again at the player's next login. Clients report on threads that must not wait for the
database: `LanguageService.report` returns at once, and `ReportedLanguageWriter` stores the language on a thread of its
own, only when it is another one than before.

## When languages are read

A player's languages are read from the database while they log in, and never on the server's thread. Only their own
login waits for them, and everything they are sent afterwards can be in their language, the reason of a refused login
included. Each platform has a place of its own for that, and for forgetting the languages:

| Platform | The login waits in | The connection has ended at |
| --- | --- | --- |
| Paper | `AsyncPlayerPreLoginEvent` | `PlayerConnectionCloseEvent`, once the connection itself is closed; for a login that came to nothing, PacketEvents' `UserDisconnectEvent`, because Paper tells its end only when the game had begun to verify it |
| Velocity | `LoginEvent` | `DisconnectEvent` |
| NeoForge | `LoginVerificationMixin`, which holds the game's verification of the login until the languages are read | `DisconnectionMixin`, when the game handles the end of the connection |

NeoForge has no event during the login that can wait. Its first one, `RegisterConfigurationTasksEvent`, comes after
checks that can turn a player away already, such as the one for missing mods.

Languages are kept for a connection, not for a player. Someone who logs in again before their last connection has ended
has two of them for a moment, and the end of the old one must not take the languages from the new one. So a platform
calls `LanguageService.load` once for every connection and `unload` once when that connection has ended, however far
the login came. `DefaultLanguageService` counts them and forgets the player with the last. While it reads a choice, a
newer one can arrive from another instance; it keeps whichever was learned last.

When the database does not answer, the login waits for `pool.connectionTimeout` (10 seconds by default). The failure
is logged, and the player joins in their client's language.

## Kicks

A player can be sent away in three phases of their connection, each with a packet of its own, and Intercept translates
the reason in all of them:

| Phase | For example | The reason's language |
| --- | --- | --- |
| Playing | `/kick`, a plugin or mod that kicks | the chosen one, else the client's |
| Configuration, just before the world | a plugin or mod that turns the player away there | the chosen one, else the client's |
| Login | the whitelist, a ban, a full server, a plugin or mod that refuses the login | the chosen one, else the client's on the last visit, else the default |

Each platform translates a refused login where it knows both the final reason and the player:

- **Paper**: `RefusedLogins`, in the packet. Plugins can refuse a login in several events, one after another, and
  listening to the last one, `PlayerLoginEvent`, turns off Paper's reconfiguration of players. PacketEvents does not
  know the player before the login has succeeded, so `PaperPlayers` finds them by the address of their connection.
- **Velocity**: `RefusedLogins`, after every other plugin in `PreLoginEvent` and `LoginEvent`, so it works without
  PacketEvents too. In `PreLoginEvent` the account is not verified: anyone can claim to be a player, so nothing is read
  for them and the reason is in the default language. The proxy's own refusals, and those of a plugin that disconnects
  the player instead of denying the event, stay in the proxy's language.
- **NeoForge**: the Mixin on the game's packet sending, as every other message. `LoginListenerMixin` tells it who logs
  in.

The game puts the reason of a ban into a line of its own, as an argument of the key
`multiplayer.disconnect.banned.reason`, which the client translates. Markers and rules are therefore looked for in a
message as a whole, and when it has none, in each argument as a text of its own (`MessageTexts`).

## One translation for every receiver

The receiver of a message only decides its language, so a packet library hands each message to `OutgoingMessages`, which
reads its text once and translates it once per language, however many players it goes to. The library itself only says
how its text becomes Adventure's and back (`TextForm`).

The receivers find each other by the text's value, because a command such as `/tellraw @a` builds an equal text for every
player. A text is kept for a twentieth of a second after its first receiver, and only the 64 newest are kept. Every change
of the messages or rules in use (`MessageService.onChange`) starts over, so a text from before a reload is never sent
after it. Translators of other plugins do not announce their changes, which is why no text is kept longer than that.

## NeoForge packaging

The mod carries its libraries instead of loading them through Attache, relocated below
`me.whereareiam.intercept.library`.
Adventure and semantica's core and Adventure format are nested jars, so every mod shares one copy of Adventure's
global translator and of `TextArgument`. NeoForge loads only the highest version a mod nests, and
adventure-platform-neoforge, which other mods bring, runs on Adventure 4 only, so the mod nests Adventure 4.26.1 and
`format-adventure-v4`, and compiles against that Adventure.

The database drivers are nested jars under their own packages. Java refuses to start a server on which two modules hold
one package, so a driver inside the mod itself would clash with every other mod that brings the same one. Relocating it
is no way out, because SQLite's native library names its classes. `NeoForgeInterceptTest` checks the finished jar.
