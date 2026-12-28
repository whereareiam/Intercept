# AGENTS.md

## Intercept At A Glance

Intercept is the **translation database of a Minecraft network**. It answers every translatable key from one catalog
(remote bundles, the network's shared messages, a server's local messages), in the language each player
chose, and translates system messages of plugins that only send text.

When changing behavior:

- keep plugins independent of Intercept: they send keys with named `TextArgument`s and register their own semantica
  translator; Intercept wins through semantica's authority, never through a dependency of theirs
- keep platform differences in the platform family and the packet library that feeds it
- keep changes in the module that owns the behavior

---

## Repository Orientation

### Core Module Map

Every folder with a `build.gradle.kts` is a module, named after its path: `intercept-interception/interception-api` is `:intercept-interception:interception-api`. A family's own folder is its wiring, and the module others depend on.

- `intercept-api`
  `InterceptAPI`, the door other plugins and mods reach the running Intercept through (registered with the core, ready once Intercept handles players), and what several families share: `LanguageService` and `LanguageApplier`, `TranslationService`, `MessageService`, the stores `SharedStore` and `LanguageStore`, `ReplicationService` and its messages, `RuntimeLifecycle` and `StartupPhase`, `LibraryLoader` and `settings.yml`. A package names its subject; its models lie in `model` below it and its enums in `type`. Consumers depend on the family api they need, never on one global api.
- `intercept-common`
  The catalog (one Semantica made of `CatalogLayers`: the defaults, which are the `Layer`s Intercept's modules bind into a set, then remote, shared and local; registered as semantica's authority in Adventure's `GlobalTranslator` through `AdventureFormat`, the semantica format of the Adventure the platform runs; `ServerPalette`, the bundles' palette with this server's own looks, goes with it to every plugin's texts), the shared messages and their folders (`translations/` with a folder per language and `all/` for the root locale, `translations/rules/`, `.cache/shared/`), polling and publishing, and players' languages.
- `intercept-interception`
  The interception family. `interception-api` holds `Surface` (chat, action bar, kick), `MessageInterceptor`, `interception.yml` and what a packet library works with: `OutgoingMessages`, and `TextForm` for the text its packets hold. `interception-common` holds markers, rules and the outgoing messages, each translated once per language whatever the number of receivers. Of the packet libraries, `interception-library/library-packetevents` serves Paper and Velocity, `interception-library/library-mixin` NeoForge through a Mixin on the game's packet sending.
- `intercept-adapter-command`
  `/language` and `/intercept publish|reload`, on Cloud with Commandant's definitions from `commands.yml`. A platform gives its players and console to them as a `CommandSource`. What they answer is declared in `message/InterceptMessages`.
- `intercept-adapter-persistence`
  `persistence-api` (published: `DatabaseService`, `DatabaseSchema`, `persistence.yml`), `persistence-common` (connection, Dialectica entities, the Strata schema stream `intercept`, the stores). Tables are declared only with Dialectica; reads and writes go through `EntityAccess`, with hand-written Jdbi only for lists through the entity mapper and the revision's atomic increment. Until the first release the schema has no migrations: a changed table needs a new database, also for development builds. From the first release on, a change of a table comes with the next numbered migration in `InterceptSchema.migrations()`, and a released migration stays as it is; `SchemaInstallerTest` checks that a migration reaches a filled database.
- `intercept-adapter-replication`
  `replication-api` (published: `ReplicationTransport`, `replication.yml`), `replication-common` (Redis transport, `MessageLineMapper` between a message and its line, `TransportReplicationService`).
- `intercept-integration/integration-placeholderapi`
  `%intercept_language%` on Paper.
- `intercept-platform/*`
  `platform-common` holds `PlatformConfiguration` (what a platform provides, semantica's Adventure format among it), `PlatformRuntime`, which puts Intercept together and starts and stops it with its server, and the formats `AdventureV5Format` (Paper, Velocity) and `AdventureV4Format` (NeoForge). `platform-paper`, `platform-velocity` and `platform-neoforge` are the platforms; `platform-bundle` packs Paper and Velocity into one jar.
- `intercept-testing`
  Live scenarios through Anvil on real Paper, Velocity and NeoForge networks. Not part of the shipped plugin.
- `build-logic/`
  `module-java` (Java 21, Lombok, common dependencies), `module-host` (Java 25, for Paper and Velocity, whose releases on Adventure 5 run on it), `module-neoforge` (NeoForge and the Adventure 4 it runs on), `module-api` (a published `-api` module), `module-assembly` (puts implementations together, and is the only kind that may depend on them), `packaging-publication`, `packaging-relocations`, `packaging-shaded-jar`, `packaging-platform-jar` and `packaging-bundle-jar`.
- `docs/content/`
  User-facing and developer-facing documentation.

### Where To Look First

- For what a family exposes, start in its `-api`; for contracts several families share, `intercept-api`.
- For how a key is looked up or what publishing does, start in `intercept-common` (`translation`, `message`).
- For a message that is or is not translated on its way to a player, start in `interception-common`, then the platform's packet library.
- For how a chosen language reaches the host, start in the platform's `LanguageApplier`.
- For tables, start in `persistence-common` (`entity`, `schema`, `store`).
- For build or packaging, check `build-logic/` and the platform's build file (NeoForge carries its libraries itself).

---

## Architecture Rules

- Keep responsibilities in the narrowest owning module; a family's root module only wires.
- Public API surfaces are `intercept-api` and every `*-api` module; they need complete Javadocs.
- Whatever starts or stops with Intercept is a `RuntimeLifecycle` in the `StartupPhase` it belongs to, bound in its family's configuration module; nothing starts outside a lifecycle. Building a lifecycle does no I/O: configuration files are read by their providers in `CONFIGURATION`, so parts inject `Provider<...>` and read the values when they start.
- `me.whereareiam.intercept` keeps its name in every jar: other plugins compile against `intercept-api`, published as `me.whereareiam.intercept:api`, and meet the running Intercept's classes, so no platform relocates Intercept's own packages.
- Paper and Velocity load libraries through Attache, whose descriptors are generated from the `attache` declarations of the modules. Intercept's classes are compiled against relocated Guice, Guava, Jackson, SnakeYAML and Jdbi (`packaging-relocations`), and Attache relocates the downloaded jars to match: a relocation in a module's `attache` block applies to every library of the application, so each is stated once, by the module that declares the library it names. Guice and Guava are relocated on Guice alone, since Cloud uses the server's Guava. A library takes its settings from one place: Attache refuses to start when two modules name the same version with different ones.
- A platform's entry class only names its host and Attache: the host verifies it before Attache has loaded Guice. Velocity builds it with its own Guice, so it is injected through `jakarta.inject`.
- The NeoForge mod does not load its libraries through Attache: it shades and relocates them, leaves the shaded modules' Attache descriptors out (a server where another mod runs Attache would read them) and so the shaded libraries' default texts (`META-INF/semantica/`, which the catalog reads and would answer other mods with; `NeoForgeInterceptTest` checks the finished jar), and nests Adventure, semantica's core, its Adventure format, ICU, Cloud and the database drivers as Jar-in-Jar, unrelocated, so mods share them. A library that keeps its packages is always nested: Java refuses to start a server on which two modules hold one package (`NeoForgeInterceptTest` checks the drivers, and the NeoForge probe nests SQLite's).
- A player's languages are kept for a connection: a platform calls `LanguageService.load` once for each, while it logs in and never on the server's thread, and `unload` once when it has ended, however far the login came. The platforms' player tests check it.
- A platform passes every language a client reports to `LanguageService.report`, which never waits for the database and stores a new one: a login is over before the client reports its language, so a refused one goes by the last visit's.
- A server loads one Adventure: Paper and Velocity run Adventure 5 and `format-adventure-v5`; the NeoForge mod nests Adventure 4 (`adventure-neoforge` in the catalog, the version adventure-platform-neoforge and other mods run on) and `format-adventure-v4`, and compiles against it. Intercept's classes outside `intercept-platform/platform-common` reach the format only through `AdventureFormat`: no other module compiles against `format-adventure-v4` or `format-adventure-v5`.
- Never change signed player chat; interception handles system messages only.

---

## Runtime And Library Conventions

- Texts are semantica messages, declared in code and never named by a key string: a text of Intercept's own is a method of `InterceptMessages` with its English as `@Default`, its `@Kind` and its `@Topic`, and `TranslationService` renders it in the language the source sees. The processor fails a text that names a colour, begins in colour or has two colours touch (`semantica.styled`), and writes the English into the jar as `META-INF/semantica/en/intercept.json`. No other language lives in this repository. A network that keeps every plugin's texts in one place reads that file from the jar it runs, so a key or argument renamed here is renamed there with the next version.
- Reuse the owner's libraries in their areas: `configura` (configuration files), `semantica` (catalog and formats), `commandant` (command definitions), `dialectica` and `strata` (tables and their streams), `attache` (runtime libraries).
- Use Java 21 code; only Paper and Velocity modules compile for Java 25.
- Follow `gradle/libs.versions.toml`; check the latest version of a new dependency instead of relying on memory.
- The owner's libraries come from the Maven registry. One that Intercept needs newer than its last release is named by its development build, such as `2.0.0-dev.28+5d1eb0f`; name the release once it is out.
- Only the Maven registry and the local Maven repository are asked for artifacts of `me.whereareiam` (`exclusiveContent` in both settings files): Maven Central at times refuses a CI machine, and Gradle ends its search at a repository that does.

---

## Build, Test, And Validation

- `./gradlew test`
- `./gradlew :check` (the code checks: Toolkit's Shipshape, a `verify<Category>` task per subject, and `verifyArchitecture`; Gradle itself has to run on Java 25, whose parser some rules read the sources with)
- `./gradlew pluginJars`
- `./gradlew test :check assembleDistribution` (the quick part of the CI checks)
- `./gradlew integrationTest` (tests that start containers: MySQL 8.4, MariaDB 11.8, PostgreSQL 17 and Redis)
- `./gradlew :intercept-testing:anvil` (every scenario), or one suite: `anvilInterceptionTest`, `anvilLanguageTest`, `anvilTranslationTest`, `anvilPublishingTest` (they need Docker; Anvil 3 comes from the Maven registry, in the version of the catalog)

The code checks are binding: change the code a finding names. The root build file exempts a place only where the rule cannot hold, such as one that must catch whatever another plugin throws, and states the reason.

Unit tests take Intercept's own contracts from the test fixtures of `intercept-api` (`InMemoryLanguageService`, `RecordingMessageService` and the like); Mockito stands in for the server and for libraries only.

Live tests:

- packages by behaviour (`interception`, `language`, `translation`, `publishing`), one class per behaviour; the class's tag is its suite, and `environment/ScenarioSuitesTest` checks every scenario is in exactly one
- `@InterceptNetwork(platform = ..., remote = ...)` starts two instances on PostgreSQL and Redis containers (`environment/`); a scenario meant for every platform is one private method with a test per platform (`onPaper`, `onVelocity`, `onNeoForge`)
- `player/Player` connects a player to one instance (the same name is one player, on two instances or twice on one), runs commands and waits for chat text; `player/Administrator` writes files into Intercept's folder, publishes, runs console commands and sends system messages as a plugin would
- a server runs a command after Anvil has returned from it, so follow every step with a wait for what it does: `sees` for chat text; `publish` waits for the instance's own reply; `seesPublished` for a text the other instance published, which it takes up on its own time, so the message is sent again until it shows the text
- every server has a flat world and a view distance of two chunks: a login on Paper waits for the chunks around the spawn, and a CI machine can need longer to generate a normal world's than a login may last; Minecraft 1.21.1 never finishes stopping while chunks are generated that a player has just left and entered again
- Velocity has no login limit, because every simulated player has the same address and a second one could not join within three seconds of the first
- Paper and Velocity keep the libraries Intercept downloads between runs (`~/.anvil`): without them Intercept does not start, and Maven Central at times refuses a CI machine
- `fixture/` holds the texts every network starts with and the remote bundles
- every network has the probe (`src/probePaper`, `src/probeVelocity`, `src/probeNeoForge`), a plugin or mod as Intercept meets others: it turns a player away before they enter the world, on Velocity by a ban, and on Paper has its own semantica translator, to show the authority at work
- a failed scenario keeps its network under `intercept-testing/build/anvil/`; read the `anvil-console.log` files there
- add or update a scenario when a change affects what a player sees

See `docs/content/contributing/testing/`.

---

## Branching And Pull Requests

### Branch Flow

- Build each feature, fix, or isolated piece of work in its own `feature/...` branch.
- Merge feature work into `dev` through a pull request. Pull requests are merged by rebase: each commit lands on `dev` as written, so a branch holds clean conventional commits and no fixups.
- Releases are cut from `dev`: publishing the release draft tags the current `dev`.

### Pull Request Checks

- Every pull request gets the metadata check (title and label) and the checks: `test`, the code checks (`:check`) and `assembleDistribution`, `integrationTest`, and one job per scenario suite (`interception`, `language`, `translation`, `publishing`).
- The `dev` ruleset requires every one of these checks, so no pull request merges with a failing or missing check unless an administrator bypasses it.
- Dependabot groups minor and patch updates into one pull request per ecosystem, and a major update gets a pull request of its own. Our own libraries (`me.whereareiam*`) share one pull request, major updates included. `dependabot-auto-merge.yml` turns on auto-merge for a pull request without a major update, so it merges once the checks pass; one with a major update waits for review. The merge goes through a GitHub App, because a merge by `GITHUB_TOKEN` would not start the workflows of the push to `dev`; its `MERGE_APP_CLIENT_ID` and `MERGE_APP_PRIVATE_KEY` are Dependabot secrets, since a run Dependabot starts gets no Actions secrets. When the checks gain or rename a job, update the required checks of the ruleset.
- Label a pull request with exactly one of `feature`, `change`, `bug`, `dependencies`, or with `skip-changelog`; `major` may accompany a category.
- A run keeps as artifacts only what someone downloads: `intercept-plugins-<version>` from a development build or release, and `test-results`, `test-results-integration` or `test-results-scenarios-<suite>` when a test failed.
- Development builds are started manually and publish a development build of the next release (`1.0.0-dev.204+a92e014`: the release the draft resolves to, the commits since the last release, and the commit), resolved by devops' `release/version/resolve`: to Maven, and as a GitHub pre-release of that name with the plugin and mod files and the changes since the previous pre-release (the release categories of `.github/release-drafter.yml` under a development heading; the steps are devops' `release/notes/compose`, `release/prerelease/create` and `release/files/attach`, the last one shared with the release). The workflow token makes it, so it starts no release workflow and the release draft keeps counting from the last release. A published GitHub release publishes Maven artifacts and attaches the distribution; a manual run of the release workflow only verifies the release again.
- Entry workflows only select a trigger and call `reusable-verify.yml` and `reusable-publish.yml`; shared steps come from `whereareiam/devops`, the ones only Intercept needs from `.github/actions/`.
- The Gradle build cache is on. Pull requests only read caches, so `build-cache.yml` compiles on every push to `dev` and writes the Gradle cache, and runs the marker scenarios once on each platform so `.github/actions/scenario-cache` saves the servers, their workspaces and Intercept's libraries, which the scenario jobs only restore; when the checks start running other tasks before their tests, add those tasks to its command, and when another file decides what the servers download, add it to that action's `key-files`.

### Issues

- A suggestion opens with `suggestion`, the label of an idea not decided on yet. An accepted one trades it for `feature` or `change`; a declined one is closed as not planned.
- A bug report opens with `bug`.

### Release Notes

A merged pull request lands in the release draft as `* <title> ([#<number>](<url>))`, under the category of its label. The draft is written for server admins and players, so the title and the label decide what they read.

#### Titles

- use the strict format `Area: Description`, with a past-tense description of what changed for the reader: `Introduced`, `Changed`, `Fixed`, `Removed`
- describe the effect, not the implementation: `Languages: Fixed a choice not reaching the proxy`, not `Replication: Published LanguageChosen from the backend`
- the draft sorts by the exact area, so spell an area exactly as listed below

Areas for admins and players:

`Commands`, `Configuration`, `Database`, `Interception`, `Languages`, `Messages`, `Platform`, `Replication`

- reuse an existing area whenever one fits; a new admin command is `Commands`, a new setting belongs to the area of its file
- add a new area only for something admins recognise by that name, such as a new surface or config file, and add it to this list, the issue template's areas and the pull request template in the same pull request
- never use module, package, or class names as an area: no `Engine`, `Pipeline`, `Capability`, `Adapter`, `Common`, `Config`

`API:` is for changes a plugin developer compiles against: the `-api` modules. The drafter moves `API:` changes out of their category into a closing "For developers" section. A change that matters to both admins and developers takes the admin area; mention the API part in the pull request body.

#### Labels

| Label | Use for | Draft section |
| --- | --- | --- |
| `feature` | something new for admins, players, or developers | What’s new |
| `change` | changed behavior, configuration, or API | Enhancements |
| `bug` | a fix for a bug that shipped in a release | Fixes |
| `dependencies` | a library update | Dependencies |
| `skip-changelog` | anything a reader of the release would not notice | not listed |

Use `skip-changelog` for:

- internal refactors with no effect on admins, players, or the public API
- build, CI, test, and documentation-only changes
- a fix for a bug that never shipped: when the broken code was introduced after the last release, the fix belongs to the work that introduced it, not to the release notes; compare against the last release tag (`git grep <symbol> <tag>`, `git log <tag>..HEAD -- <path>`) to decide
- changes to something that was itself added after the last release and never shipped

Add `major` next to the category when admins or developers must act on upgrade: configuration moved or reset without a migration, stored data that is not carried over, or an incompatible public API change. One `major` pull request makes the draft a major version.

#### Release notes file

The drafter rebuilds the draft on every push to `dev`, so text typed into the draft is lost. Everything written by hand, such as the subtitle, the summary, upgrade notes, and security callouts, lives in `.github/release-notes.md` and is changed through pull requests like any other file.

```markdown
---
version: 1.0.0
---

# Update 1.0.0 - One Network, Every Language

One or two sentences about the release.

## Upgrading

* Install fresh; earlier development builds are not supported.
```

- the content replaces the subtitle and summary placeholders of the draft only while `version` matches the version the draft resolves to; notes of a published release therefore never reach the next draft
- when a change needs a note, add it to this file in the same pull request; if the file names an already published version, start the notes of the next release by replacing the whole file and setting `version` to the version the draft shows
- keep the heading as `# Update <version> - <subtitle>`; the stores take the subtitle as the version name
- bullets in this file are not sorted into the changelog

#### Publishing a release

- fix the changelog part of the draft by editing titles and labels of merged pull requests, then rerun the `Release drafter` workflow
- the subtitle and summary come from `.github/release-notes.md`; the release workflow stops while a placeholder is left
- the summary names what admins must do on upgrade (everything labelled `major`) and calls out security fixes
- the release workflow attaches `release-notes-bbcode.txt` for stores without automatic upload, such as spigotmc.ru

---

## Documentation Rules

`docs/content/` has four sections, each a root folder: `admins/` (Server admins), `configuration/` (Configuration reference), `developers/` and `contributing/`.

- Pages outside Developers and Contributing never name classes, methods, packages or modules; say what the admin or player notices.
- The configuration reference has one page per file, each field a `<Setting>`.
- A folder exists only for two or more pages; each page is `<name>/index.md` (or `.mdx`), and each folder with several pages has a `meta.json`.
- Describe the current product; update the matching page in the same work as a user-visible change.

---

## Working Style

- Match the conventions already established in the surrounding module.
- Prefer small, scoped changes over broad cleanup unless cleanup is part of the task.
- Settle structure and naming with the owner as tree variants, one topic at a time, before building.
