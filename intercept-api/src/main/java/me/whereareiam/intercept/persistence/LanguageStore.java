package me.whereareiam.intercept.persistence;

import me.whereareiam.intercept.persistence.exception.StoreException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

/**
 * Stores the languages of players: the one they chose and the one their client reported last. Each is stored without
 * touching the other, so two servers that store one each at the same time keep both.
 */
public interface LanguageStore {
	/**
	 * Reads what is stored of a player's languages.
	 *
	 * @param uniqueId the player
	 * @return both languages, or {@link Stored#NOTHING} for a player nothing is stored of
	 * @throws StoreException when the languages cannot be read
	 */
	@NotNull Stored find(@NotNull UUID uniqueId);

	/**
	 * Stores a player's choice, replacing an earlier one.
	 *
	 * @param uniqueId the player
	 * @param language the chosen language
	 * @throws StoreException when the choice cannot be stored
	 */
	void saveChoice(@NotNull UUID uniqueId, @NotNull Locale language);

	/**
	 * Removes a player's choice.
	 *
	 * @param uniqueId the player
	 * @throws StoreException when the choice cannot be removed
	 */
	void deleteChoice(@NotNull UUID uniqueId);

	/**
	 * Stores the language a player's client reported, replacing an earlier one.
	 *
	 * @param uniqueId the player
	 * @param language the reported language
	 * @throws StoreException when the language cannot be stored
	 */
	void saveReported(@NotNull UUID uniqueId, @NotNull Locale language);

	/**
	 * What is stored of a player's languages.
	 *
	 * @param chosen   the language they chose, or {@code null} when they made no choice
	 * @param reported the language their client reported last, or {@code null} when it never reported one
	 */
	record Stored(@Nullable Locale chosen, @Nullable Locale reported) {
		/**
		 * What is stored of a player who was never here.
		 */
		public static final Stored NOTHING = new Stored(null, null);
	}
}
