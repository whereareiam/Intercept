package me.whereareiam.intercept.interception.library.mixin.hook;

import com.mojang.authlib.GameProfile;
import me.whereareiam.intercept.interception.library.mixin.JoiningPlayer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.UUID;

/**
 * Lets the game's login listener tell who logs in.
 */
@Mixin(ServerLoginPacketListenerImpl.class)
public abstract class LoginListenerMixin implements JoiningPlayer {
	@Shadow
	@Final
	MinecraftServer server;
	@Shadow
	private @Nullable GameProfile authenticatedProfile;

	@Override
	public @Nullable UUID intercept$uniqueId() {
		return authenticatedProfile == null ? null : authenticatedProfile.getId();
	}

	@Override
	public @NotNull RegistryAccess intercept$registryAccess() {
		return server.registryAccess();
	}
}
