package me.whereareiam.intercept.interception.common.rule;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.MissingNode;
import com.google.inject.Inject;
import com.google.inject.name.Named;
import lombok.RequiredArgsConstructor;
import me.whereareiam.configura.Configura;
import me.whereareiam.configura.exception.ConfigException;
import me.whereareiam.intercept.interception.type.Surface;
import me.whereareiam.intercept.message.model.RuleFile;
import org.jetbrains.annotations.NotNull;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Reads rule files. A rule in a local file replaces the shared rule with the same file and name.
 *
 * <pre>
 * # translations/rules/essentials.yml
 * no-permission:
 *   pattern: "You don't have permission: ([\\w.]+)"
 *   key: essentials.permission.missing
 *   arguments:
 *     permission: 1
 *   in: [chat, action-bar]
 *   priority: 10
 *   replace: match
 * </pre>
 */
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class RuleFileReader {
	private final @NotNull Configura configura;
	private final @Named("intercept") @NotNull Logger logger;

	/**
	 * Reads every rule of the files, skipping and logging the ones that cannot be used.
	 *
	 * @param files the files, lowest precedence first
	 * @return the rules, highest priority first
	 */
	public @NotNull List<Rule> read(@NotNull List<RuleFile> files) {
		Map<String, Rule> rules = new LinkedHashMap<>();
		for (RuleFile file : files)
			for (Rule rule : read(file)) rules.put(rule.getId(), rule);

		return rules.values().stream()
				.sorted(Comparator.comparingInt(Rule::getPriority).reversed())
				.toList();
	}

	private List<Rule> read(RuleFile file) {
		String prefix = stem(file.getPath()) + "/";

		return definitions(file).properties().stream()
				.map(definition -> read(prefix + definition.getKey(), definition.getValue()))
				.flatMap(Optional::stream)
				.toList();
	}

	// A document that is no map of names has no properties, and so no rules.
	private JsonNode definitions(RuleFile file) {
		try {
			return configura.readNode(file.getContent().getBytes(StandardCharsets.UTF_8));
		} catch (ConfigException failure) {
			String folder = file.isLocal() ? "translations/local/rules/" : "translations/rules/";
			logger.log(Level.WARNING, "Cannot read " + folder + file.getPath(), failure);
			return MissingNode.getInstance();
		}
	}

	private Optional<Rule> read(String id, JsonNode definition) {
		try {
			return Optional.of(compile(id, configura.mapper().treeToValue(definition, RuleDefinition.class)));
		} catch (JsonProcessingException | IllegalArgumentException failure) {
			logger.warning("Cannot use rule " + id + ": " + failure.getMessage());
			return Optional.empty();
		}
	}

	private static Rule compile(String id, RuleDefinition definition) {
		// A name with nothing below it is read as no definition at all.
		if (definition == null || definition.getPattern() == null || definition.getKey() == null || definition.getKey().isBlank())
			throw new IllegalArgumentException("a rule needs a pattern and a key");

		return Rule.builder()
				.id(id)
				.pattern(pattern(definition.getPattern()))
				.key(definition.getKey())
				.arguments(definition.getArguments())
				.surfaces(surfaces(definition.getIn()))
				.priority(definition.getPriority())
				.replacement(replacement(definition.getReplace()))
				.build();
	}

	private static Pattern pattern(String expression) {
		try {
			return Pattern.compile(expression);
		} catch (PatternSyntaxException failure) {
			throw new IllegalArgumentException("its pattern is invalid: " + failure.getDescription(), failure);
		}
	}

	private static List<Surface> surfaces(List<String> words) {
		if (words.isEmpty()) return List.of(Surface.CHAT);

		return words.stream()
				.map(word -> Surface.of(word).orElseThrow(() -> new IllegalArgumentException("no message is shown in \"" + word + "\"")))
				.toList();
	}

	private static Replacement replacement(String word) {
		return Replacement.of(word)
				.orElseThrow(() -> new IllegalArgumentException("it replaces \"" + word + "\" instead of match or whole"));
	}

	private static String stem(String path) {
		int dot = path.lastIndexOf('.');
		return dot < 0 ? path : path.substring(0, dot);
	}
}
