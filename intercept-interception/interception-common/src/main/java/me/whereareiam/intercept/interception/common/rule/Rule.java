package me.whereareiam.intercept.interception.common.rule;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import me.whereareiam.intercept.interception.type.Surface;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

/**
 * A compiled rule: a message whose plain text matches the pattern becomes the rule's key.
 */
@Value
@Builder
public class Rule {
	/**
	 * The rule's name, prefixed by its file: {@code essentials/no-permission}.
	 */
	@NotNull String id;
	/**
	 * The pattern a message's plain text is searched for.
	 */
	@NotNull Pattern pattern;
	/**
	 * The key to render.
	 */
	@NotNull String key;
	/**
	 * The argument names, each with the number or the name of the group its value is taken from.
	 */
	@Singular
	@NotNull Map<String, String> arguments;
	/**
	 * Where the rule applies.
	 */
	@Singular
	@NotNull Set<Surface> surfaces;
	/**
	 * Rules with a higher priority are tried first.
	 */
	int priority;
	/**
	 * What of the message the rendered key replaces.
	 */
	@NotNull Replacement replacement;

	/**
	 * Reads the message one match becomes.
	 *
	 * @param match a match of this rule's pattern
	 * @return the key with its named arguments; a group that matched nothing is empty text
	 */
	public @NotNull Message message(@NotNull MatchResult match) {
		Message message = Message.of(key);
		for (Map.Entry<String, String> argument : arguments.entrySet()) {
			String value = group(match, argument.getValue());
			message = message.with(argument.getKey(), value == null ? "" : value);
		}

		return message;
	}

	private static String group(MatchResult match, String group) {
		return group.chars().allMatch(Character::isDigit) ? match.group(Integer.parseInt(group)) : match.group(group);
	}
}
