package me.whereareiam.intercept.adapter.replication;

import com.google.inject.Guice;
import com.google.inject.Injector;
import me.whereareiam.intercept.common.Intercept;
import me.whereareiam.intercept.lifecycle.TestHost;
import me.whereareiam.intercept.model.config.Settings;
import me.whereareiam.intercept.model.replication.ReloadRequested;
import me.whereareiam.intercept.replication.ReplicationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReplicationConfigurationTest {
	@TempDir
	Path dataPath;

	// Jedis is not on this test's class path, as on a server that leaves replication off.
	@Test
	void anInstanceOnItsOwnNeedsNoRedis() {
		Injector injector = Guice.createInjector(
				new TestHost(dataPath),
				new ReplicationConfiguration(),
				binder -> binder.bind(Settings.class).toInstance(new Settings())
		);
		Intercept intercept = injector.getInstance(Intercept.class);
		intercept.start();

		List<ReloadRequested> received = new ArrayList<>();
		ReplicationService replication = injector.getInstance(ReplicationService.class);
		replication.subscribe(ReloadRequested.class, received::add);
		replication.publish(new ReloadRequested());
		intercept.stop();

		assertEquals(List.of(), received);
	}
}
