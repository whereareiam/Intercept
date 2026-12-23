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
 * A player who is kicked while they play reads the reason in the language they chose. On Velocity the server behind the
 * proxy kicks them, and the proxy shows its reason inside a sentence of its own.
 */
@Tag("interception")
class KickTest {
	@Test
	@InterceptNetwork(platform = PAPER)
	void onPaper(ScenarioContext anvil) {
		aKickShowsTheReasonInTheChosenLanguage(anvil);
	}

	@Test
	@InterceptNetwork(platform = VELOCITY)
	void onVelocity(ScenarioContext anvil) {
		aKickShowsTheReasonInTheChosenLanguage(anvil);
	}

	@Test
	@InterceptNetwork(platform = NEOFORGE)
	void onNeoForge(ScenarioContext anvil) {
		aKickShowsTheReasonInTheChosenLanguage(anvil);
	}

	private static void aKickShowsTheReasonInTheChosenLanguage(ScenarioContext anvil) {
		Player alice = Player.join(anvil, "Alice", A);
		alice.command("language de").sees(Texts.GERMAN_CHOSEN);

		Administrator.on(anvil, A).kick("Alice", "<lang key=test.greeting player=Alice>");

		alice.seesKick("Willkommen, Alice!");
	}
}
