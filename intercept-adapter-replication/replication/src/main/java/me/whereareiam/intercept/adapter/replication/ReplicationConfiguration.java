package me.whereareiam.intercept.adapter.replication;

import com.google.inject.AbstractModule;
import com.google.inject.multibindings.Multibinder;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.replication.ReplicationService;
import me.whereareiam.intercept.replication.transport.Replication;

/**
 * Binds replication, which goes through Redis once {@code replication.yml} turns it on.
 */
public final class ReplicationConfiguration extends AbstractModule {
	@Override
	protected void configure() {
		bind(Replication.class).toProvider(ReplicationProvider.class);
		bind(ReplicationService.class).to(TransportReplicationService.class);

		Multibinder<RuntimeLifecycle> lifecycles = Multibinder.newSetBinder(binder(), RuntimeLifecycle.class);
		lifecycles.addBinding().to(ReplicationProvider.class);
		lifecycles.addBinding().to(TransportReplicationService.class);
	}
}
