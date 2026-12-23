package me.whereareiam.intercept.interception.library.mixin;

import net.minecraft.core.RegistryAccess;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A player who is not in the world yet, but logs in or has their client configured: the game's listener of that phase,
 * as Intercept's Mixin lets it tell what a message to the player needs.
 */
public interface JoiningPlayer {
	/**
	 * Returns who is joining.
	 *
	 * @return the player's unique id, or {@code null} until the game has verified it, early in the login
	 */
	@Nullable UUID intercept$uniqueId();

	/**
	 * Returns the registries of the player's server, which the contents of a text refer to.
	 *
	 * @return the registries
	 */
	@NotNull RegistryAccess intercept$registryAccess();
}
