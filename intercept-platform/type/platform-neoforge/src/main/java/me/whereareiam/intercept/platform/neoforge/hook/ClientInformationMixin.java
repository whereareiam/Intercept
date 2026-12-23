package me.whereareiam.intercept.platform.neoforge.hook;

import me.whereareiam.intercept.platform.neoforge.NeoForgePlayers;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.ServerboundClientInformationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells {@link NeoForgePlayers} what a client tells of itself while the game configures it, its language among it.
 */
@Mixin(ServerConfigurationPacketListenerImpl.class)
public abstract class ClientInformationMixin extends ServerCommonPacketListenerImpl {
	private ClientInformationMixin(MinecraftServer server, Connection connection, CommonListenerCookie cookie) {
		super(server, connection, cookie);
	}

	@Inject(method = "handleClientInformation", at = @At("TAIL"))
	private void intercept$tell(ServerboundClientInformationPacket packet, CallbackInfo callback) {
		NeoForgePlayers.configured(getOwner().getId(), packet.information());
	}
}
