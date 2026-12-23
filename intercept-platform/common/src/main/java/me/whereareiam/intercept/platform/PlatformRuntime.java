package me.whereareiam.intercept.platform;

import com.google.inject.Guice;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.adapter.command.CommandConfiguration;
import me.whereareiam.intercept.adapter.persistence.PersistenceConfiguration;
import me.whereareiam.intercept.adapter.replication.ReplicationConfiguration;
import me.whereareiam.intercept.common.CommonConfiguration;
import me.whereareiam.intercept.common.Intercept;
import me.whereareiam.intercept.interception.InterceptionConfiguration;
import org.jetbrains.annotations.NotNull;

import java.util.logging.Level;

/**
 * Intercept on a server or proxy, from its start to its stop: the shared parts, persistence, replication, interception
 * and commands, put together with the platform's own configuration.
 */
@RequiredArgsConstructor
public class PlatformRuntime {
	private final @NotNull PlatformConfiguration platform;

	private Intercept intercept;

	/**
	 * Puts Intercept together and starts it. A server runs on without an Intercept that cannot start, so the failure is
	 * logged and not passed on.
	 *
	 * @return whether it started
	 */
	public final boolean start() {
		try {
			Intercept built = build();
			built.start();
			intercept = built;

			return true;
		} catch (RuntimeException failure) {
			platform.getLogger().log(Level.SEVERE, "Intercept cannot start; the server runs without it", failure);
			return false;
		}
	}

	/**
	 * Stops Intercept, if it started.
	 */
	public final void stop() {
		if (intercept != null) intercept.stop();
		intercept = null;
	}

	private Intercept build() {
		return Guice.createInjector(
				new CommonConfiguration(),
				new PersistenceConfiguration(),
				new ReplicationConfiguration(),
				new InterceptionConfiguration(),
				new CommandConfiguration(),
				platform
		).getInstance(Intercept.class);
	}
}
