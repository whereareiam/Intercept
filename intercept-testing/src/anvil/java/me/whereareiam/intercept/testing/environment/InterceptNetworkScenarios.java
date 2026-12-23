package me.whereareiam.intercept.testing.environment;

import me.whereareiam.anvil.api.model.process.Distribution;
import me.whereareiam.anvil.api.model.process.MinecraftProxy;
import me.whereareiam.anvil.api.model.process.MinecraftServer;
import me.whereareiam.anvil.api.model.scenario.AnvilScenario;
import me.whereareiam.anvil.api.model.workspace.AssetSource;
import me.whereareiam.anvil.api.model.workspace.WorkspaceAsset;
import me.whereareiam.anvil.api.model.workspace.WorkspaceCache;
import me.whereareiam.anvil.api.model.workspace.WorkspacePlan;
import me.whereareiam.anvil.api.type.CacheIdentity;
import me.whereareiam.anvil.api.type.Platforms;
import me.whereareiam.anvil.integration.junit.AnvilScenarioFactory;
import me.whereareiam.intercept.testing.fixture.Bundles;
import me.whereareiam.intercept.testing.fixture.Texts;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

import static me.whereareiam.intercept.testing.environment.InterceptNetwork.A;
import static me.whereareiam.intercept.testing.environment.InterceptNetwork.B;
import static me.whereareiam.intercept.testing.environment.InterceptNetwork.LOBBY_A;
import static me.whereareiam.intercept.testing.environment.InterceptNetwork.LOBBY_B;

/**
 * Builds the network an {@link InterceptNetwork} declaration describes. The servers and proxies run the releases
 * Intercept compiles against, each pinned to one build.
 */
public final class InterceptNetworkScenarios implements AnvilScenarioFactory<InterceptNetwork> {
	private static final Distribution PAPER = Distribution.remote("26.3", "205");
	private static final Distribution VELOCITY = Distribution.remote("4.3.1", "45");
	private static final Distribution NEOFORGE = Distribution.remote("1.21.1", "21.1.252");

	private static final String SETTINGS = """
			instance: %s
			languages: [en, de]
			revisionPoll: 2s
			""";
	private static final String PERSISTENCE = """
			type: POSTGRES
			host: "${anvil.process.postgres.host}"
			port: ${anvil.process.postgres.port}
			database: intercept
			username: intercept
			password: intercept
			""";
	private static final String REPLICATION = """
			enabled: true
			host: "${anvil.process.redis.host}"
			port: ${anvil.process.redis.port}
			""";

	@Override
	public @NotNull AnvilScenario create(@NotNull InterceptNetwork network) {
		AnvilScenario.AnvilScenarioBuilder scenario = AnvilScenario.builder()
				.name("intercept-" + network.platform().name().toLowerCase(Locale.ROOT) + remoteName(network))
				.entrypoint(A)
				.container(Containers.postgres())
				.container(Containers.redis());
		if (network.remote() != RemoteBundles.NONE) scenario.container(Containers.bundles(network.remote()));

		return switch (network.platform()) {
			case PAPER -> scenario.server(paper(A, network)).server(paper(B, network)).build();
			case VELOCITY -> scenario
					.server(lobby(LOBBY_A))
					.server(lobby(LOBBY_B))
					.proxy(velocity(A, LOBBY_A, network))
					.proxy(velocity(B, LOBBY_B, network))
					.build();
			case NEOFORGE -> scenario.server(neoforge(A, network)).server(neoforge(B, network)).build();
		};
	}

	private static MinecraftServer paper(String name, InterceptNetwork network) {
		WorkspacePlan.WorkspacePlanBuilder plan = WorkspacePlan.builder()
				.asset(asset("packetevents-paper", AssetSource.artifact("packetevents-paper"), Path.of("plugins", "packetevents.jar")))
				.asset(asset("intercept-paper", AssetSource.artifact("intercept-paper"), Path.of("plugins", "Intercept.jar")))
				.asset(asset("probe-paper", AssetSource.artifact("probe-paper"), Path.of("plugins", "probe.jar")))
				.cache(libraries(network));

		return server(name, Platforms.PAPER, PAPER)
				.workspace(intercept(plan, name, network).build())
				.memoryMegabytes(1536)
				.build();
	}

	private static MinecraftServer lobby(String name) {
		return server(name, Platforms.PAPER, PAPER).memoryMegabytes(1024).build();
	}

	// Every simulated player has the same address, and Velocity refuses a login within three seconds of the last one
	// from that address. Without the limit, a second player can join as soon as the first one is in.
	private static MinecraftProxy velocity(String name, String lobby, InterceptNetwork network) {
		WorkspacePlan.WorkspacePlanBuilder plan = WorkspacePlan.builder()
				.asset(asset("packetevents-velocity", AssetSource.artifact("packetevents-velocity"), Path.of("plugins", "packetevents.jar")))
				.asset(asset("intercept-velocity", AssetSource.artifact("intercept-velocity"), Path.of("plugins", "Intercept.jar")))
				.asset(asset("probe-velocity", AssetSource.artifact("probe-velocity"), Path.of("plugins", "probe.jar")))
				.cache(libraries(network));

		return MinecraftProxy.builder()
				.name(name)
				.platform(Platforms.VELOCITY)
				.distribution(VELOCITY)
				.server(lobby)
				.defaultServer(lobby)
				.setting("advanced.login-ratelimit", "0")
				.workspace(intercept(plan, name, network).build())
				.build();
	}

	private static MinecraftServer neoforge(String name, InterceptNetwork network) {
		WorkspacePlan.WorkspacePlanBuilder plan = WorkspacePlan.builder()
				.asset(asset("intercept-neoforge", AssetSource.artifact("intercept-neoforge"), Path.of("mods", "intercept.jar")))
				.asset(asset("probe-neoforge", AssetSource.artifact("probe-neoforge"), Path.of("mods", "probe.jar")));

		return server(name, Platforms.NEOFORGE, NEOFORGE)
				.workspace(intercept(plan, name, network).build())
				.memoryMegabytes(2048)
				.build();
	}

	// Paper lets a player in only once the chunks around the spawn exist. Generating them in a normal world can take a
	// machine with few processors longer than a login may last; a flat world is made at once.
	// Minecraft 1.21.1 never finishes stopping while chunks are generated that a player has just left and entered again.
	// Players who see no further than two chunks leave next to none.
	private static MinecraftServer.MinecraftServerBuilder server(String name, String platform, Distribution distribution) {
		return MinecraftServer.builder()
				.name(name)
				.platform(platform)
				.distribution(distribution)
				.setting("level-type", "minecraft:flat")
				.setting("view-distance", "2");
	}

	// On Paper and Velocity, Intercept does not start before Attache has its libraries, and Maven Central at times
	// refuses a CI machine. Attache downloads only what the folder lacks, so a rebuilt plugin keeps it.
	private static WorkspaceCache libraries(InterceptNetwork network) {
		return WorkspaceCache.builder()
				.group("intercept-libraries")
				.path(network.platform().getFolder().resolve(".libraries"))
				.identity(CacheIdentity.PROCESS)
				.build();
	}

	// Intercept's configuration files and the local texts of Texts, in the platform's folder.
	private static WorkspacePlan.WorkspacePlanBuilder intercept(WorkspacePlan.WorkspacePlanBuilder plan, String instance, InterceptNetwork network) {
		Path folder = network.platform().getFolder();
		String settings = SETTINGS.formatted(instance) + Bundles.settings(network.remote());

		plan.asset(asset("intercept-settings-" + instance + remoteName(network), settings, folder.resolve("settings.yml")))
				.asset(asset("intercept-persistence", PERSISTENCE, folder.resolve("persistence.yml")))
				.asset(asset("intercept-replication", REPLICATION, folder.resolve("replication.yml")));
		for (Map.Entry<Path, String> text : Texts.local().entrySet()) {
			Path file = folder.resolve("translations").resolve("local").resolve(text.getKey());
			plan.asset(asset("intercept-text-" + text.getKey().toString().replace('/', '-'), text.getValue(), file));
		}

		return plan;
	}

	private static String remoteName(InterceptNetwork network) {
		return network.remote() == RemoteBundles.NONE ? "" : "-remote-" + network.remote().name().toLowerCase(Locale.ROOT);
	}

	private static WorkspaceAsset asset(String group, AssetSource source, Path target) {
		return WorkspaceAsset.builder().group(group).source(source).target(target).build();
	}

	private static WorkspaceAsset asset(String group, String text, Path target) {
		return asset(group, AssetSource.text(text), target);
	}
}
