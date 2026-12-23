package me.whereareiam.intercept.platform.velocity.command;

import com.velocitypowered.api.proxy.Player;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.adapter.command.CommandSource;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A Velocity command source: a player or the proxy's console.
 */
@RequiredArgsConstructor
public final class VelocityCommandSource implements CommandSource {
	/**
	 * The source Velocity passes to commands.
	 */
	@Getter
	private final @NotNull com.velocitypowered.api.command.CommandSource source;

	@Override
	public @Nullable UUID uniqueId() {
		return source instanceof Player player ? player.getUniqueId() : null;
	}

	@Override
	public @NotNull String name() {
		return source instanceof Player player ? player.getUsername() : "console";
	}

	@Override
	public boolean hasPermission(@NotNull String permission) {
		return source.hasPermission(permission);
	}

	@Override
	public void send(@NotNull Component message) {
		source.sendMessage(message);
	}
}
