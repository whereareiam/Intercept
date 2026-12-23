package me.whereareiam.intercept.testing.language;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.intercept.testing.environment.Containers;
import me.whereareiam.intercept.testing.environment.InterceptNetwork;
import me.whereareiam.intercept.testing.fixture.Texts;
import me.whereareiam.intercept.testing.player.Administrator;
import me.whereareiam.intercept.testing.player.Player;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static me.whereareiam.intercept.testing.environment.InterceptNetwork.A;
import static me.whereareiam.intercept.testing.environment.InterceptNetwork.B;
import static me.whereareiam.intercept.testing.environment.Platform.NEOFORGE;
import static me.whereareiam.intercept.testing.environment.Platform.PAPER;
import static me.whereareiam.intercept.testing.environment.Platform.VELOCITY;

/**
 * A player joins although the database cannot be reached. Their login waits until Intercept gives up on it, and they
 * see the language of their client instead of the one they chose.
 */
@Tag("language")
class UnreachableDatabaseTest {
	@Test
	@InterceptNetwork(platform = PAPER)
	void onPaper(ScenarioContext anvil) {
		aPlayerJoinsInTheLanguageOfTheirClient(anvil);
	}

	@Test
	@InterceptNetwork(platform = VELOCITY)
	void onVelocity(ScenarioContext anvil) {
		aPlayerJoinsInTheLanguageOfTheirClient(anvil);
	}

	@Test
	@InterceptNetwork(platform = NEOFORGE)
	void onNeoForge(ScenarioContext anvil) {
		aPlayerJoinsInTheLanguageOfTheirClient(anvil);
	}

	private static void aPlayerJoinsInTheLanguageOfTheirClient(ScenarioContext anvil) {
		Player.join(anvil, "Alice", A).command("language de").sees(Texts.GERMAN_CHOSEN);
		anvil.processes().stop(Containers.POSTGRES);

		Player onB = Player.logIn(anvil, "Alice", B).enters(Player.SOON);

		Administrator.on(anvil, B).tell("Alice", "<lang key=test.greeting player=Alice>");
		onB.sees("Welcome, Alice!");
	}
}
