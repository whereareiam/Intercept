package me.whereareiam.intercept.interception.common;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A marker's shape as configured: {@code <lang>} opens with {@code <}, is named {@code lang} and closes with
 * {@code >}, and matches {@code <lang key="essentials.motd" player="Alice">}. Its attribute {@code key} names the
 * message, and every other attribute is a named argument.
 */
@Getter(AccessLevel.PACKAGE)
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
final class MarkerFormat {
	private static final Pattern ATTRIBUTE = Pattern.compile("([\\w.-]+)\\s*=\\s*(?:\"([^\"]*)\"|([^\\s\"]+))");

	/**
	 * Finds one marker; its first group holds the attributes.
	 */
	private final @NotNull Pattern pattern;

	/**
	 * Reads a configured shape.
	 *
	 * @param shape the shape, at least three characters, such as {@code <lang>} or {@code [lang]}
	 * @return the format
	 * @throws IllegalArgumentException when the shape is too short
	 */
	static @NotNull MarkerFormat of(@NotNull String shape) {
		if (shape.length() < 3) throw new IllegalArgumentException("A marker needs an opening, a name and a closing: " + shape);

		int last = shape.length() - 1;
		String opening = Pattern.quote(shape.substring(0, 1));
		String name = Pattern.quote(shape.substring(1, last));
		String closing = Pattern.quote(shape.substring(last));
		String attributes = "((?:\"[^\"]*\"|[^\"\\" + shape.charAt(last) + "])*)";

		return new MarkerFormat(Pattern.compile(opening + name + "\\s+" + attributes + closing));
	}

	/**
	 * Reads the message a marker asks for.
	 *
	 * @param marker a match of {@link #getPattern()}
	 * @return the message with its arguments, or {@code null} when the marker names no key
	 */
	@Nullable Message read(@NotNull MatchResult marker) {
		Map<String, String> values = new LinkedHashMap<>();
		Matcher attribute = ATTRIBUTE.matcher(marker.group(1));
		while (attribute.find()) values.put(attribute.group(1), attribute.group(2) != null ? attribute.group(2) : attribute.group(3));

		String key = values.remove("key");
		if (key == null || key.isBlank()) return null;

		Message message = Message.of(key);
		for (Map.Entry<String, String> value : values.entrySet()) message = message.with(value.getKey(), value.getValue());

		return message;
	}
}
