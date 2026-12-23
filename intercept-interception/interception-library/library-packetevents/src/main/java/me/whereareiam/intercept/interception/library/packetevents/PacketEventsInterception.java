package me.whereareiam.intercept.interception.library.packetevents;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.EventManager;
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.type.StartupPhase;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Registers the platform's packet listeners with PacketEvents while Intercept runs.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class PacketEventsInterception implements RuntimeLifecycle {
	private final @NotNull Set<PacketListener> listeners;
	private final List<PacketListenerCommon> registered = new ArrayList<>();

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.INTERCEPTION;
	}

	@Override
	public void initialize() {
		EventManager events = PacketEvents.getAPI().getEventManager();
		for (PacketListener listener : listeners) registered.add(events.registerListener(listener, PacketListenerPriority.HIGH));
	}

	@Override
	public void shutdown() {
		registered.forEach(PacketEvents.getAPI().getEventManager()::unregisterListener);
		registered.clear();
	}
}
