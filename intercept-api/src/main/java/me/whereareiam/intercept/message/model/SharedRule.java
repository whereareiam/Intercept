package me.whereareiam.intercept.message.model;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;

/**
 * A shared file of interception rules.
 */
@Value
public class SharedRule {
	/**
	 * The path inside {@code rules/}, such as {@code essentials.yml}.
	 */
	@NotNull String path;
	@NotNull String content;
	@NotNull String author;
	@NotNull Instant changedAt;
}
