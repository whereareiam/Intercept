package me.whereareiam.intercept.interception.common;

import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.intercept.interception.common.rule.RuleFileReader;
import me.whereareiam.intercept.interception.config.Interception;
import me.whereareiam.intercept.interception.type.Surface;
import me.whereareiam.intercept.message.RecordingMessageService;
import me.whereareiam.intercept.model.message.RuleFile;
import me.whereareiam.intercept.translation.PlainTranslationService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DefaultMessageInterceptorTest {
	private static final String RULES = """
			no-permission:
			  pattern: "You don't have permission: ([\\\\w.]+)"
			  key: essentials.permission.missing
			  arguments:
			    permission: 1
			""";

	private final Interception interception = new Interception();
	private final RecordingMessageService messages = new RecordingMessageService();
	private final DefaultMessageInterceptor interceptor = new DefaultMessageInterceptor(
			new PlainTranslationService(),
			() -> interception,
			new RuleFileReader(Configura.builder().format(Format.YAML).build(), Logger.getAnonymousLogger()),
			messages
	);

	@BeforeEach
	void useRules() {
		use(RULES);
	}

	@Test
	void aMarkerBecomesItsKeyInTheReceiversLanguage() {
		Component result = interceptor.intercept(
				Surface.CHAT,
				Component.text("» <lang key=essentials.motd player=Alice> «"),
				Locale.GERMAN
		);

		assertEquals("» [de essentials.motd player=Alice] «", plain(result));
	}

	@Test
	void aMarkerWithoutAKeyStays() {
		Component result = interceptor.intercept(Surface.CHAT, Component.text("<lang player=Alice>"), Locale.GERMAN);

		assertEquals("<lang player=Alice>", plain(result));
	}

	@Test
	void aMatchingRuleReplacesTheMatchedPart() {
		Component result = interceptor.intercept(
				Surface.CHAT,
				Component.text("Error: You don't have permission: essentials.fly"),
				Locale.ENGLISH
		);

		assertEquals("Error: [en essentials.permission.missing permission=essentials.fly]", plain(result));
	}

	@Test
	void aPatternThatLooksAtTheTextAroundItsMatchFillsItsArguments() {
		use("""
				greeting:
				  pattern: "(?<=Welcome, )(?<player>\\\\w+)(?=!)"
				  key: essentials.greeting
				  arguments:
				    player: player
				""");

		Component result = interceptor.intercept(Surface.CHAT, Component.text("Welcome, Alice!"), Locale.GERMAN);

		assertEquals("Welcome, [de essentials.greeting player=Alice]!", plain(result));
	}

	@Test
	void aMarkerInTheReasonOfABanIsReplaced() {
		Component until = Component.translatable("multiplayer.disconnect.banned.expiration", Component.text("tomorrow"));
		Component ban = Component.translatable("multiplayer.disconnect.banned.reason", Component.text("<lang key=ban.griefing>"));

		Component result = interceptor.intercept(Surface.KICK, ban.append(until), Locale.GERMAN);

		assertEquals(
				Component.translatable("multiplayer.disconnect.banned.reason", Component.text("[de ban.griefing]")).append(until),
				result
		);
	}

	@Test
	void aRuleReplacesTheArgumentItMatches() {
		Component result = interceptor.intercept(
				Surface.CHAT,
				Component.translatable("chat.type.admin", Component.text("Server"), Component.text("You don't have permission: x")),
				Locale.ENGLISH
		);

		assertEquals(
				Component.translatable(
						"chat.type.admin",
						Component.text("Server"),
						Component.text("[en essentials.permission.missing permission=x]")
				),
				result
		);
	}

	@Test
	void aRuleForTheWholeMessageLeavesNothingOfIt() {
		use(RULES + "  replace: whole\n");

		Component result = interceptor.intercept(
				Surface.CHAT,
				Component.text("Error: You don't have permission: essentials.fly"),
				Locale.ENGLISH
		);

		assertEquals("[en essentials.permission.missing permission=essentials.fly]", plain(result));
	}

	@Test
	void aMessageWithoutMarkersOrRulesAndATurnedOffSurfaceAreLeftAlone() {
		assertNull(interceptor.intercept(Surface.CHAT, Component.text("Hello"), Locale.ENGLISH));

		interception.of(Surface.KICK).setEnabled(false);
		assertNull(interceptor.intercept(Surface.KICK, Component.text("<lang key=a.b>"), Locale.ENGLISH));
	}

	@Test
	void rulesApplyOnlyToTheirSurfaces() {
		assertNull(interceptor.intercept(Surface.KICK, Component.text("You don't have permission: x"), Locale.ENGLISH));
	}

	@Test
	void theNextMessageFollowsNewRuleFiles() {
		Component message = Component.text("You don't have permission: x");
		assertEquals(
				"[en essentials.permission.missing permission=x]",
				plain(interceptor.intercept(Surface.CHAT, message, Locale.ENGLISH))
		);

		use(RULES.replace("permission.missing", "permission.denied"));

		assertEquals(
				"[en essentials.permission.denied permission=x]",
				plain(interceptor.intercept(Surface.CHAT, message, Locale.ENGLISH))
		);
	}

	private void use(String rules) {
		messages.use(List.of(new RuleFile("essentials.yml", rules, false)));
	}

	private static String plain(Component component) {
		return PlainTextComponentSerializer.plainText().serialize(component);
	}
}
