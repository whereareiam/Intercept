package me.whereareiam.intercept.testing.language;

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
 * A player who logs in while their last connection is still open keeps the language they chose. Paper and NeoForge let
 * the new connection in and end the old one; Velocity refuses the new one, and the old one stays.
 */
@Tag("language")
class SecondLoginTest {
	@Test
	@InterceptNetwork(platform = PAPER)
	void onPaper(ScenarioContext anvil) {
		aPlayerWhoTakesOverTheirConnectionKeepsTheLanguage(anvil);
	}

	@Test
	@InterceptNetwork(platform = NEOFORGE)
	void onNeoForge(ScenarioContext anvil) {
		aPlayerWhoTakesOverTheirConnectionKeepsTheLanguage(anvil);
	}

	@Test
	@InterceptNetwork(platform = VELOCITY)
	void onVelocity(ScenarioContext anvil) {
		Player alice = Player.join(anvil, "Alice", A);
		alice.command("language de").sees(Texts.GERMAN_CHOSEN);

		Player.logIn(anvil, "Alice", A).isSentAway();

		Administrator.on(anvil, A).tell("Alice", "<lang key=test.greeting player=Alice>");
		alice.sees("Willkommen, Alice!");
	}

	private static void aPlayerWhoTakesOverTheirConnectionKeepsTheLanguage(ScenarioContext anvil) {
		Player.join(anvil, "Alice", A).command("language de").sees(Texts.GERMAN_CHOSEN);

		Player again = Player.join(anvil, "Alice", A);

		Administrator.on(anvil, A).tell("Alice", "<lang key=test.greeting player=Alice>");
		again.sees("Willkommen, Alice!");
	}
}
