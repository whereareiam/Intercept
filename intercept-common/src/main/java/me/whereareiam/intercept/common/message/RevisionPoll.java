package me.whereareiam.intercept.common.message;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.StartupPhase;
import me.whereareiam.intercept.message.MessageService;
import me.whereareiam.intercept.model.config.Settings;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Looks in the database, at the interval of {@code settings.yml}, for a revision another instance published, in case
 * replication is off or missed it.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class RevisionPoll implements RuntimeLifecycle {
	private final @NotNull MessageService messages;
	private final @NotNull Provider<Settings> settings;
	private final @Named("intercept") @NotNull Logger logger;

	private ScheduledExecutorService poller;

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.RUNTIME;
	}

	@Override
	public void initialize() {
		long interval = settings.get().getRevisionPoll().toMillis();
		poller = Executors.newSingleThreadScheduledExecutor(task -> Thread.ofPlatform()
				.daemon()
				.name("Intercept revision poll")
				.unstarted(task));

		poller.scheduleWithFixedDelay(this::poll, interval, interval, TimeUnit.MILLISECONDS);
	}

	@Override
	public void shutdown() {
		if (poller != null) poller.shutdownNow();
		poller = null;
	}

	private void poll() {
		try {
			messages.refresh(-1);
		} catch (RuntimeException failure) {
			// The executor would never poll again after a failure, and the next poll may find the database up.
			logger.log(Level.WARNING, "Cannot look for a newer revision of the shared messages", failure);
		}
	}
}
