package me.whereareiam.intercept.testing.interception;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.intercept.testing.environment.InterceptNetwork;
import me.whereareiam.intercept.testing.fixture.Texts;
import me.whereareiam.intercept.testing.player.Administrator;
import me.whereareiam.intercept.testing.player.Player;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static me.whereareiam.intercept.testing.environment.InterceptNetwork.A;
import static me.whereareiam.intercept.testing.environment.Platform.NEOFORGE;
import static me.whereareiam.intercept.testing.environment.Platform.PAPER;
import static me.whereareiam.intercept.testing.environment.Platform.VELOCITY;

/**
 * A message to every player, which Intercept translates once per language, reaches each of them in their own.
 */
@Tag("interception")
class BroadcastTest {
	@Test
	@InterceptNetwork(platform = PAPER)
	void onPaper(ScenarioContext anvil) {
		aBroadcastReachesEachPlayerInTheirLanguage(anvil);
	}

	@Test
	@InterceptNetwork(platform = VELOCITY)
	void onVelocity(ScenarioContext anvil) {
		aBroadcastReachesEachPlayerInTheirLanguage(anvil);
	}

	@Test
	@InterceptNetwork(platform = NEOFORGE)
	void onNeoForge(ScenarioContext anvil) {
		aBroadcastReachesEachPlayerInTheirLanguage(anvil);
	}

	private static void aBroadcastReachesEachPlayerInTheirLanguage(ScenarioContext anvil) {
		Player alice = Player.join(anvil, "Alice", A);
		Player bob = Player.join(anvil, "Bob", A);
		bob.command("language de").sees(Texts.GERMAN_CHOSEN);

		Administrator.on(anvil, A).tell("@a", "<lang key=test.greeting player=Carol>");

		alice.sees("Welcome, Carol!");
		bob.sees("Willkommen, Carol!");
	}
}
