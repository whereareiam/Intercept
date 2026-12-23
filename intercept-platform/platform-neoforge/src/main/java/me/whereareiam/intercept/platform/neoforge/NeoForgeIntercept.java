package me.whereareiam.intercept.platform.neoforge;

import com.mojang.logging.LogUtils;
import me.whereareiam.intercept.platform.PlatformRuntime;
import me.whereareiam.intercept.platform.Slf4jHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLDedicatedServerSetupEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Intercept on NeoForge. It starts when the dedicated server is set up, before the server builds its commands, so
 * Intercept's commands are there from the start, and stops when the server has stopped.
 */
@Mod("intercept")
public final class NeoForgeIntercept {
	private final PlatformRuntime runtime = new PlatformRuntime(new NeoForgeConfiguration(
			FMLPaths.GAMEDIR.get().resolve("intercept"),
			Slf4jHandler.logger(LogUtils.getLogger())
	));

	public NeoForgeIntercept(@NotNull IEventBus modBus) {
		modBus.addListener(FMLDedicatedServerSetupEvent.class, event -> runtime.start());
		NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> runtime.stop());
	}
}
