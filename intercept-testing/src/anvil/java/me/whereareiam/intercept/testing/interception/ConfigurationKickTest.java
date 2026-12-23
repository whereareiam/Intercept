package me.whereareiam.intercept.testing.interception;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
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

/**
 * A player whom a plugin or mod turns away before they enter the world, while the server configures their game, reads
 * the reason in the language they chose on another server.
 */
@Tag("interception")
class ConfigurationKickTest {
	@Test
	@InterceptNetwork(platform = PAPER)
	void onPaper(ScenarioContext anvil) {
		aPlayerTurnedAwayReadsTheReasonInTheChosenLanguage(anvil);
	}

	@Test
	@InterceptNetwork(platform = NEOFORGE)
	void onNeoForge(ScenarioContext anvil) {
		aPlayerTurnedAwayReadsTheReasonInTheChosenLanguage(anvil);
	}

	private static void aPlayerTurnedAwayReadsTheReasonInTheChosenLanguage(ScenarioContext anvil) {
		Player.join(anvil, "Alice", A).command("language de").sees(Texts.GERMAN_CHOSEN);
		Administrator.on(anvil, B).turnAway("Alice", "<lang key=test.greeting player=Alice>");

		Player.logIn(anvil, "Alice", B).seesKick("Willkommen, Alice!");
	}
}
