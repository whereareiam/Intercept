package me.whereareiam.intercept.adapter.command;

import com.google.inject.AbstractModule;
import com.google.inject.multibindings.Multibinder;
import com.google.inject.multibindings.ProvidesIntoSet;
import me.whereareiam.configura.Configura;
import me.whereareiam.intercept.adapter.command.definition.Commands;
import me.whereareiam.intercept.adapter.command.definition.CommandsProvider;
import me.whereareiam.intercept.adapter.command.message.GeneratedInterceptMessages;
import me.whereareiam.intercept.adapter.command.message.InterceptMessages;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.source.file.ClasspathSource;

/**
 * Binds Intercept's commands, what they answer and {@code commands.yml}. The platform provides the Cloud command manager
 * they are registered on.
 */
public final class CommandConfiguration extends AbstractModule {
	@Override
	protected void configure() {
		bind(Commands.class).toProvider(CommandsProvider.class);
		bind(InterceptMessages.class).to(GeneratedInterceptMessages.class);

		Multibinder<RuntimeLifecycle> lifecycles = Multibinder.newSetBinder(binder(), RuntimeLifecycle.class);
		lifecycles.addBinding().to(CommandsProvider.class);
		lifecycles.addBinding().to(InterceptCommands.class);
	}

	// The English of the answers, for the catalog's lowest layer.
	@ProvidesIntoSet
	Layer answers(Configura configura) {
		return Layer.of(ClasspathSource.of(InterceptMessages.class, configura), Layer.DEFAULTS);
	}
}
