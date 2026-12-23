package me.whereareiam.intercept.platform.neoforge.hook;

import me.whereareiam.intercept.platform.neoforge.NeoForgePlayers;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells {@link NeoForgePlayers} that a connection has ended. Every connection ends here once, whether its player was
 * in the world, still being configured or logging in. The game and other mods have seen the player off by then, so a
 * mod that handles their logout still finds the language they chose.
 */
@Mixin(Connection.class)
public abstract class DisconnectionMixin {
	@Inject(
			method = "handleDisconnection",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/network/PacketListener;onDisconnect(Lnet/minecraft/network/DisconnectionDetails;)V",
					shift = At.Shift.AFTER
			)
	)
	private void intercept$end(CallbackInfo callback) {
		NeoForgePlayers.ended((Connection) (Object) this);
	}
}
