package me.whereareiam.intercept.platform.neoforge.hook;

import com.mojang.authlib.GameProfile;
import me.whereareiam.intercept.platform.neoforge.NeoForgePlayers;
import net.minecraft.network.Connection;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Makes a login wait until {@link NeoForgePlayers} has read the player's chosen language. The game verifies a login
 * again on every tick until it has let the player in or refused them, so leaving a tick out delays this login and
 * nothing else.
 */
@Mixin(ServerLoginPacketListenerImpl.class)
public abstract class LoginVerificationMixin {
	@Shadow
	@Final
	Connection connection;

	@Inject(method = "verifyLoginAndFinishConnectionSetup", at = @At("HEAD"), cancellable = true)
	private void intercept$awaitLanguage(GameProfile profile, CallbackInfo callback) {
		if (!NeoForgePlayers.isReady(connection, profile.getId())) callback.cancel();
	}
}
