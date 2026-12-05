package me.whereareiam.intercept.common.translation;

import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import me.whereareiam.semantica.issue.Check;
import me.whereareiam.semantica.message.ResolvedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.Translator;
import org.jetbrains.annotations.NotNull;

/**
 * Semantica's Adventure format of the Adventure the platform runs: {@code format-adventure-v5} on Paper and Velocity,
 * {@code format-adventure-v4} on NeoForge. Only one Adventure is loaded on a server, so the catalog's authority, its
 * named arguments and its rendering come from the format of that Adventure, which the platform chooses.
 */
public interface AdventureFormat {
	/**
	 * Returns the check that reports texts whose markup the policy does not allow.
	 *
	 * @param policy the tags texts may use
	 * @return the check, for the catalog's builder
	 */
	@NotNull Check check(@NotNull TagPolicy policy);

	/**
	 * Renders a resolved message with the tags a policy allows.
	 *
	 * @param policy  the tags its literal parts may use
	 * @param message the message
	 * @return the component
	 */
	@NotNull Component render(@NotNull TagPolicy policy, @NotNull ResolvedMessage message);

	/**
	 * Creates the translator that answers keys from a catalog as the authority of this Adventure's
	 * {@link GlobalTranslator}: the translators plugins register for their own keys step aside whenever it has the key.
	 *
	 * @param semantica the catalog
	 * @param policy    the tags its texts may use
	 * @return the translator, to add to the {@link GlobalTranslator}
	 */
	@NotNull Translator authority(@NotNull Semantica semantica, @NotNull TagPolicy policy);

	/**
	 * Wraps a value as a named argument of a translatable component, which the authority reads by its name.
	 *
	 * @param name  the argument's name, as messages write it
	 * @param value the value
	 * @return the argument
	 */
	@NotNull ComponentLike argument(@NotNull String name, @NotNull Value value);
}
