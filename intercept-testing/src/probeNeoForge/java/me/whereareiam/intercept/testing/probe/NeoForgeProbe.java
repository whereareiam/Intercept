package me.whereareiam.intercept.testing.probe;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ConfigurationTask;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.event.RegisterConfigurationTasksEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * A mod as Intercept meets them, which knows nothing of it. Told to, it turns a player away while NeoForge configures
 * their game, before they enter the world, with a reason it does not translate.
 */
@Mod("interceptprobe")
public final class NeoForgeProbe {
	// The players to turn away, by name, and the reason each of them reads.
	private final Map<String, Component> turnedAway = new ConcurrentHashMap<>();

	public NeoForgeProbe(IEventBus modBus) {
		modBus.addListener(this::onConfiguration);
		NeoForge.EVENT_BUS.addListener(this::onCommands);
	}

	private void onConfiguration(RegisterConfigurationTasksEvent event) {
		if (!(event.getListener() instanceof ServerConfigurationPacketListenerImpl player)) return;

		Component reason = turnedAway.get(player.getOwner().getName());
		if (reason != null) event.register(new Refusal(player, reason));
	}

	private void onCommands(RegisterCommandsEvent event) {
		event.getDispatcher().register(Commands.literal("probe-turn-away")
				.then(Commands.argument("player", StringArgumentType.word())
						.then(Commands.argument("reason", StringArgumentType.greedyString())
								.executes(this::turnAway))));
	}

	private int turnAway(CommandContext<CommandSourceStack> context) {
		String player = StringArgumentType.getString(context, "player");
		turnedAway.put(player, Component.literal(StringArgumentType.getString(context, "reason")));
		context.getSource().sendSuccess(() -> Component.literal("The probe turns " + player + " away."), false);

		return 1;
	}

	/**
	 * The step of a player's configuration that ends it.
	 */
	private record Refusal(ServerConfigurationPacketListenerImpl player, Component reason) implements ConfigurationTask {
		private static final Type TYPE = new Type("interceptprobe:refusal");

		@Override
		public void start(Consumer<Packet<?>> sender) {
			player.disconnect(reason);
		}

		@Override
		public Type type() {
			return TYPE;
		}
	}
}
