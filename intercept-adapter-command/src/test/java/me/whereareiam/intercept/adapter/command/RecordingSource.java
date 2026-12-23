package me.whereareiam.intercept.adapter.command;

import lombok.Getter;
import me.whereareiam.intercept.command.CommandSource;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A command's source without a server, for tests: it remembers the replies as plain text and has every permission but
 * those taken from it.
 */
final class RecordingSource implements CommandSource {
	private final @Nullable UUID uniqueId;
	private final Set<String> missing = new HashSet<>();

	/**
	 * What this source was sent, in order.
	 */
	@Getter
	private final List<String> replies = new ArrayList<>();

	private RecordingSource(@Nullable UUID uniqueId) {
		this.uniqueId = uniqueId;
	}

	static @NotNull RecordingSource player() {
		return new RecordingSource(UUID.randomUUID());
	}

	static @NotNull RecordingSource console() {
		return new RecordingSource(null);
	}

	void takeAway(@NotNull String permission) {
		missing.add(permission);
	}

	@Override
	public @Nullable UUID uniqueId() {
		return uniqueId;
	}

	@Override
	public @NotNull String name() {
		return uniqueId == null ? "console" : "Alice";
	}

	@Override
	public boolean hasPermission(@NotNull String permission) {
		return !missing.contains(permission);
	}

	@Override
	public void send(@NotNull Component message) {
		replies.add(PlainTextComponentSerializer.plainText().serialize(message));
	}
}
