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
 * A banned player who tries to log in again reads the reason in the language they chose, and one who never chose any in
 * the language their game had on their last visit. The game refuses them on Paper and NeoForge, and a plugin on
 * Velocity, before their game can tell the language it has now.
 */
@Tag("interception")
class RefusedLoginTest {
	@Test
	@InterceptNetwork(platform = PAPER)
	void onPaper(ScenarioContext anvil) {
		aRefusedLoginShowsItsReasonInThePlayersLanguage(anvil);
	}

	@Test
	@InterceptNetwork(platform = VELOCITY)
	void onVelocity(ScenarioContext anvil) {
		aRefusedLoginShowsItsReasonInThePlayersLanguage(anvil);
	}

	@Test
	@InterceptNetwork(platform = NEOFORGE)
	void onNeoForge(ScenarioContext anvil) {
		aRefusedLoginShowsItsReasonInThePlayersLanguage(anvil);
	}

	private static void aRefusedLoginShowsItsReasonInThePlayersLanguage(ScenarioContext anvil) {
		Player alice = Player.join(anvil, "Alice", A);
		alice.command("language de").sees(Texts.GERMAN_CHOSEN);
		Player bob = Player.join(anvil, "Bob", A, "de_de");

		Administrator.on(anvil, A)
				.ban("Alice", "<lang key=test.greeting player=Alice>")
				.ban("Bob", "<lang key=test.greeting player=Bob>");
		alice.isSentAway();
		bob.isSentAway();

		Player.logIn(anvil, "Alice", A).seesKick("Willkommen, Alice!");
		Player.logIn(anvil, "Bob", A).seesKick("Willkommen, Bob!");
	}
}
