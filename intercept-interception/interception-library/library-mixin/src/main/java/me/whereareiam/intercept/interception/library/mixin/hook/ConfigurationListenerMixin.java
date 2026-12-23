package me.whereareiam.intercept.interception.library.mixin.hook;

import me.whereareiam.intercept.interception.library.mixin.ConfiguringPlayer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.UUID;

/**
 * Lets the game's configuration listener tell who its player is and what a message to them needs.
 */
@Mixin(ServerConfigurationPacketListenerImpl.class)
public abstract class ConfigurationListenerMixin extends ServerCommonPacketListenerImpl implements ConfiguringPlayer {
	@Shadow
	private ClientInformation clientInformation;

	private ConfigurationListenerMixin(MinecraftServer server, Connection connection, CommonListenerCookie cookie) {
		super(server, connection, cookie);
	}

	@Override
	public @NotNull UUID intercept$uniqueId() {
		return getOwner().getId();
	}

	@Override
	public @NotNull ClientInformation intercept$clientInformation() {
		return clientInformation;
	}

	@Override
	public @NotNull RegistryAccess intercept$registryAccess() {
		return server.registryAccess();
	}
}
