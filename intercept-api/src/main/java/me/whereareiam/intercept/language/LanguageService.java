package me.whereareiam.intercept.language;

import me.whereareiam.intercept.exception.StoreException;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The languages of players. The one a player chooses is stored for the whole network, applied on every server the player
 * is on and replicated to the other instances, so a player keeps their language when they switch servers.
 *
 * <p>A player without a choice sees the language their client reports. It reports it only after the login, so until then
 * they see the one it reported on their last visit, which is stored as well.</p>
 */
public interface LanguageService {
	/**
	 * Returns the language a player on this instance chose.
	 *
	 * @param uniqueId the player
	 * @return the chosen language, or empty when the player follows their client or is not on this instance
	 */
	@NotNull Optional<Locale> chosen(@NotNull UUID uniqueId);

	/**
	 * Returns the language a player on this instance sees: their choice, or else the language their client reported last,
	 * on this visit or an earlier one, or else the network's default language. A reported language whose code could not be
	 * read counts as none.
	 *
	 * @param uniqueId the player
	 * @return the language to render messages in; the default one for a player who is not on this instance
	 */
	@NotNull Locale effective(@NotNull UUID uniqueId);

	/**
	 * Stores a player's choice, applies it on this server and tells the other instances.
	 *
	 * @param uniqueId the player
	 * @param language one of {@link #available()}
	 * @throws IllegalArgumentException when the language is not available
	 * @throws StoreException           when the choice cannot be stored; the player then keeps the language they had
	 */
	void choose(@NotNull UUID uniqueId, @NotNull Locale language);

	/**
	 * Removes a player's choice, so they follow their client again.
	 *
	 * @param uniqueId the player
	 * @throws StoreException when the choice cannot be removed; the player then keeps it
	 */
	void reset(@NotNull UUID uniqueId);

	/**
	 * Reads the stored languages of a player into this instance before they join, and from then on follows the choices
	 * they make on other instances.
	 *
	 * <p>Two connections of one player can overlap, as when they join again before their old connection has ended. So a
	 * platform loads the languages once for every connection and calls {@link #unload(UUID)} once when that connection has
	 * ended, whether they could be read or not. The player is forgotten with their last connection.</p>
	 *
	 * <p>This waits for the database, so a platform calls it on another thread than the server's. A choice that is made
	 * and a language that is reported in the meantime are kept, as they are newer than the stored ones.</p>
	 *
	 * @param uniqueId the player
	 * @throws StoreException when the languages cannot be read
	 */
	void load(@NotNull UUID uniqueId);

	/**
	 * Tells this instance the language a player's client reports. A platform does so each time the client reports one.
	 * When it is another one than last time, it is stored for the whole network, so it is known at the player's next
	 * login, before their client has reported one again.
	 *
	 * <p>This does not wait for the database, so a platform calls it on whichever thread it learns the language on.</p>
	 *
	 * @param uniqueId the player, whose languages are loaded; for anyone else this does nothing
	 * @param language the reported language, or {@link Locale#ROOT} when the client's code for it cannot be read
	 */
	void report(@NotNull UUID uniqueId, @NotNull Locale language);

	/**
	 * Tells this instance that a connection the player's languages were loaded for has ended.
	 *
	 * @param uniqueId the player
	 */
	void unload(@NotNull UUID uniqueId);

	/**
	 * Returns the languages players may choose, as configured in {@code settings.yml}.
	 *
	 * @return the available languages
	 */
	@NotNull Set<Locale> available();

	/**
	 * Returns the network's default language, as configured in {@code settings.yml}.
	 *
	 * @return the language of a player nothing is known about
	 */
	@NotNull Locale defaultLanguage();
}
