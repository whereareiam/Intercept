package me.whereareiam.intercept.testing.player;

import me.whereareiam.anvil.api.process.ConsoleWatch;
import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.anvil.capability.dispatch.Dispatch;
import me.whereareiam.intercept.testing.environment.Platform;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * What an administrator does on one instance of a test network: edits Intercept's files, publishes them and runs
 * console commands, and has a plugin without translations send players a system message, kick, ban or turn them away.
 *
 * <pre>{@code
 * Administrator.on(anvil, InterceptNetwork.A)
 *         .write(Path.of("translations", "en", "test.yml"), "news: \"Fresh news\"\n")
 *         .publish();
 * }</pre>
 */
public final class Administrator {
	private final ScenarioContext anvil;
	private final String instance;
	private final Platform platform;

	private Administrator(ScenarioContext anvil, String instance) {
		this.anvil = anvil;
		this.instance = instance;
		this.platform = Platform.of(anvil);
	}

	/**
	 * Acts on one instance.
	 *
	 * @param anvil    the network
	 * @param instance the server or proxy
	 * @return the administrator
	 */
	public static Administrator on(ScenarioContext anvil, String instance) {
		return new Administrator(anvil, instance);
	}

	/**
	 * Writes a file into Intercept's folder while the instance runs.
	 *
	 * @param file     the file, relative to Intercept's folder, such as {@code translations/en/test.yml}
	 * @param contents what it holds
	 * @return this administrator
	 */
	public Administrator write(Path file, String contents) {
		String path = slashes(platform.getFolder().resolve(file));
		try {
			anvil.processes().get(instance).files().write(path, contents);
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}

		return this;
	}

	/**
	 * Sends the changes in {@code translations/} to every instance and waits until this one reports them published.
	 * The other instance takes them up on its own time: see {@link Player#seesPublished(String, Runnable)}.
	 *
	 * @return this administrator
	 */
	public Administrator publish() {
		return console("intercept publish", "Published revision");
	}

	/**
	 * Runs a command on the instance's console. A server runs it after the work it already has, so wait for what the
	 * command does.
	 *
	 * @param command the command, without its slash
	 * @return this administrator
	 */
	public Administrator console(String command) {
		run(instance, command);
		return this;
	}

	private Administrator console(String command, String answer) {
		ConsoleWatch output = anvil.processes().get(instance).console().watch();
		console(command);
		output.printed(answer, Player.SOON);

		return this;
	}

	/**
	 * Sends players a system message, as a plugin without translations would: from the instance itself, or on
	 * Velocity from the server behind the proxy.
	 *
	 * @param receivers a player's name, or {@code @a} for everyone on that server
	 * @param text      the message's text
	 * @return this administrator
	 */
	public Administrator tell(String receivers, String text) {
		run(platform.sender(instance), "tellraw " + receivers + " \"" + text + "\"");
		return this;
	}

	/**
	 * Kicks a player from the instance itself, or on Velocity from the server behind the proxy.
	 *
	 * @param player the player's name
	 * @param reason why, as a plugin without translations would write it
	 * @return this administrator
	 */
	public Administrator kick(String player, String reason) {
		run(platform.sender(instance), "kick " + player + " " + reason);
		return this;
	}

	/**
	 * Bans a player who is on the instance: with the game's own command, or on Velocity, which has none, through the
	 * probe, as a ban plugin would. They are sent away, and every login after that is refused. The game takes a name it
	 * does not know for a Mojang account, so a player who was never on the instance is not banned.
	 *
	 * @param player the player's name
	 * @param reason why, as a plugin without translations would write it
	 * @return this administrator
	 */
	public Administrator ban(String player, String reason) {
		String command = platform == Platform.VELOCITY ? "probe-ban" : "ban";
		return console(command + " " + player + " " + reason, "Banned " + player);
	}

	/**
	 * Has the probe turn a player away from now on, each time the instance configures their game before they enter the
	 * world. The probes of Paper and NeoForge can, Velocity's cannot.
	 *
	 * @param player the player's name
	 * @param reason why, as a plugin without translations would write it
	 * @return this administrator
	 */
	public Administrator turnAway(String player, String reason) {
		return console("probe-turn-away " + player + " " + reason, "The probe turns " + player + " away.");
	}

	// The process's files take a workspace-relative path with forward slashes.
	private static String slashes(Path path) {
		List<String> parts = new ArrayList<>();
		for (Path part : path) parts.add(part.toString());

		return String.join("/", parts);
	}

	private void run(String process, String command) {
		anvil.processes().get(process).capability(Dispatch.class).execute(command);
	}
}
