package me.whereareiam.intercept.interception.library.mixin;

import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.ClientInformation;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * A player whose client the game still configures, before they are in the world: the game's configuration listener, as
 * Intercept's Mixin lets it tell what a message to the player needs.
 */
public interface ConfiguringPlayer {
	/**
	 * Returns who is joining.
	 *
	 * @return the player's unique id
	 */
	@NotNull UUID intercept$uniqueId();

	/**
	 * Returns what the player's client told of itself, its language among it.
	 *
	 * @return the client's information; the game's defaults, with English, until the client has sent it
	 */
	@NotNull ClientInformation intercept$clientInformation();

	/**
	 * Returns the registries of the player's server, which the contents of a text refer to.
	 *
	 * @return the registries
	 */
	@NotNull RegistryAccess intercept$registryAccess();
}
