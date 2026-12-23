package me.whereareiam.intercept.message.model;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.Locale;

/**
 * A message the network changed from the remote text.
 */
@Value
public class SharedMessage {
	@NotNull Locale language;
	@NotNull String key;
	/**
	 * The file in {@code translations/<language>/} it is written to, such as {@code essentials.yml}.
	 */
	@NotNull String file;
	@NotNull String text;
	@NotNull String author;
	@NotNull Instant changedAt;
}
