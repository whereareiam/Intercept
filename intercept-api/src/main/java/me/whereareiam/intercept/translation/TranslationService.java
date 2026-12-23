package me.whereareiam.intercept.translation;

import me.whereareiam.semantica.Message;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * Renders keys from the network's catalog: the remote bundles, the shared messages and this server's local
 * messages, highest last.
 */
public interface TranslationService {
	/**
	 * Tells whether the catalog has a key in any language.
	 *
	 * @param key the key, such as {@code essentials.motd}
	 * @return whether the catalog can render it
	 */
	boolean has(@NotNull String key);

	/**
	 * Renders a message in a language, falling back through the language chain to the default language.
	 *
	 * <pre>{@code
	 * Message chosen = Message.of("intercept.language.chosen").with("language", "Deutsch");
	 * Component text = translations.render(chosen, Locale.GERMAN);
	 * }</pre>
	 *
	 * @param message  the key with the values of its named arguments, each of a kind a message shows
	 * @param language the language to render in
	 * @return the rendered text; the key itself when no layer has it
	 */
	@NotNull Component render(@NotNull Message message, @NotNull Locale language);

	/**
	 * Reloads every layer, including the remote bundles.
	 */
	void reload();
}
