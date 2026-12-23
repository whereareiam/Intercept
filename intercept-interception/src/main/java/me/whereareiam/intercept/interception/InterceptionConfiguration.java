package me.whereareiam.intercept.interception;

import com.google.inject.AbstractModule;
import com.google.inject.TypeLiteral;
import com.google.inject.multibindings.Multibinder;
import me.whereareiam.intercept.interception.common.DefaultMessageInterceptor;
import me.whereareiam.intercept.interception.common.InterceptionProvider;
import me.whereareiam.intercept.interception.common.outgoing.DefaultOutgoingMessages;
import me.whereareiam.intercept.interception.config.Interception;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import net.kyori.adventure.text.Component;

/**
 * Binds the interceptor, {@code interception.yml} and the outgoing messages of packet libraries whose text is
 * Adventure's. A platform adds the packet library, and the outgoing messages of one with a text of its own.
 */
public final class InterceptionConfiguration extends AbstractModule {
	@Override
	protected void configure() {
		bind(Interception.class).toProvider(InterceptionProvider.class);
		bind(MessageInterceptor.class).to(DefaultMessageInterceptor.class);
		bind(new TypeLiteral<OutgoingMessages<Component>>() {
		}).to(new TypeLiteral<DefaultOutgoingMessages<Component>>() {
		});

		Multibinder.newSetBinder(binder(), RuntimeLifecycle.class).addBinding().to(InterceptionProvider.class);
	}
}
