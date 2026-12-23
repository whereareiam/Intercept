package me.whereareiam.intercept.interception.common.rule;

import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.intercept.interception.type.Surface;
import me.whereareiam.intercept.model.message.RuleFile;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import java.util.regex.Matcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleFileReaderTest {
	private static final String ESSENTIALS = """
			no-permission:
			  pattern: "You don't have permission: ([\\\\w.]+)(?<world> in \\\\w+)?"
			  key: essentials.permission.missing
			  arguments:
			    permission: 1
			    world: world
			  in: [chat, action-bar]
			  priority: 10
			  replace: whole
			""";

	private final RuleFileReader reader = new RuleFileReader(
			Configura.builder().format(Format.YAML).build(),
			Logger.getAnonymousLogger()
	);

	@Test
	void aRuleBecomesItsKeyWithTheGroupsItNames() {
		Rule rule = read(ESSENTIALS).getFirst();

		assertEquals("essentials/no-permission", rule.getId());
		assertEquals(Set.of(Surface.CHAT, Surface.ACTION_BAR), rule.getSurfaces());
		assertEquals(Replacement.WHOLE, rule.getReplacement());

		Matcher match = rule.getPattern().matcher("You don't have permission: essentials.fly");
		assertTrue(match.find());
		assertEquals(
				Message.of("essentials.permission.missing").with("permission", "essentials.fly").with("world", ""),
				rule.message(match)
		);
	}

	@Test
	void whatARuleLeavesOutHasItsDefault() {
		Rule rule = read("""
				greeting:
				  pattern: "Hello"
				  key: essentials.greeting
				  arguments:
				  in:
				  replace:
				""").getFirst();

		assertEquals(Set.of(Surface.CHAT), rule.getSurfaces());
		assertEquals(0, rule.getPriority());
		assertEquals(Replacement.MATCH, rule.getReplacement());
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"{pattern: \"(\", key: essentials.broken}",
			"{pattern: \"x\"}",
			"{pattern: \"x\", key: essentials.broken, in: [title]}",
			"{pattern: \"x\", key: essentials.broken, replace: half}",
			"{pattern: \"x\", key: essentials.broken, arguments: {player: }}",
			"[x]",
			""
	})
	void aRuleThatCannotBeUsedIsSkippedAlone(String broken) {
		List<Rule> rules = read(ESSENTIALS + "broken: " + broken + "\n");

		assertEquals(List.of("essentials/no-permission"), rules.stream().map(Rule::getId).toList());
	}

	@Test
	void aFileThatCannotBeReadIsSkippedAlone() {
		List<Rule> rules = reader.read(List.of(
				new RuleFile("broken.yml", "no-permission: [", false),
				new RuleFile("empty.yml", "", false),
				new RuleFile("essentials.yml", ESSENTIALS, false)
		));

		assertEquals(1, rules.size());
	}

	@Test
	void aLocalRuleReplacesTheSharedOneOfTheSameFileAndName() {
		String local = """
				no-permission:
				  pattern: "Nope"
				  key: essentials.local
				""";

		List<Rule> rules = reader.read(List.of(
				new RuleFile("essentials.yml", ESSENTIALS, false),
				new RuleFile("essentials.yml", local, true)
		));

		assertEquals(1, rules.size());
		assertEquals("essentials.local", rules.getFirst().getKey());
		assertEquals(Replacement.MATCH, rules.getFirst().getReplacement());
	}

	@Test
	void theRuleWithTheHighestPriorityIsTriedFirst() {
		List<Rule> rules = read("""
				first: {pattern: "x", key: a}
				second: {pattern: "x", key: b, priority: 5}
				third: {pattern: "x", key: c}
				""");

		assertEquals(List.of("b", "a", "c"), rules.stream().map(Rule::getKey).toList());
	}

	private List<Rule> read(String content) {
		return reader.read(List.of(new RuleFile("essentials.yml", content, false)));
	}
}
