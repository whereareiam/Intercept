package me.whereareiam.intercept.interception.library.mixin.hook;

import me.whereareiam.intercept.interception.library.mixin.PacketTranslation;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Hands every packet to {@link PacketTranslation} before it is written. This is the one method all of them pass: the
 * game sends messages through the player's listener, but hands the reason of a kick straight to the connection.
 */
@Mixin(Connection.class)
public abstract class PacketSendMixin {
	@ModifyVariable(
			method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;Z)V",
			at = @At("HEAD"),
			argsOnly = true
	)
	private Packet<?> intercept$translate(Packet<?> packet) {
		return PacketTranslation.rewrite((Connection) (Object) this, packet);
	}
}
