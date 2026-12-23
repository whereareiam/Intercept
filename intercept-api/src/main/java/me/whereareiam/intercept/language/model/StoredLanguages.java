package me.whereareiam.intercept.language.model;

import lombok.Value;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * What is stored of a player's languages.
 */
@Value
public class StoredLanguages {
	/**
	 * What is stored of a player who was never here.
	 */
	public static final StoredLanguages NONE = new StoredLanguages(null, null);

	/**
	 * The language they chose, or {@code null} when they made no choice.
	 */
	@Nullable Locale chosen;
	/**
	 * The language their client reported last, {@link Locale#ROOT} when its code could not be read, or {@code null} when it
	 * never reported one.
	 */
	@Nullable Locale reported;
}
