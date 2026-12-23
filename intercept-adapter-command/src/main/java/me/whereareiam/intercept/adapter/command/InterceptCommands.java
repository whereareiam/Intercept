package me.whereareiam.intercept.adapter.command;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.Commandant;
import me.whereareiam.commandant.key.CommandantKeys;
import me.whereareiam.intercept.adapter.command.definition.CommandDefinition;
import me.whereareiam.intercept.adapter.command.definition.CommandDefinitionAdapter;
import me.whereareiam.intercept.adapter.command.definition.Commands;
import me.whereareiam.intercept.adapter.command.executor.LanguageCommand;
import me.whereareiam.intercept.adapter.command.executor.PublishCommand;
import me.whereareiam.intercept.adapter.command.executor.ReloadCommand;
import me.whereareiam.intercept.command.CommandSource;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.lifecycle.StartupPhase;
import org.incendo.cloud.Command;
import org.incendo.cloud.CommandManager;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Function;

/**
 * Registers {@code /language} and the {@code /intercept} subcommands, each under the names, permission and
 * switch {@code commands.yml} gives it.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class InterceptCommands implements RuntimeLifecycle {
	private static final String ROOT = "intercept";

	private final @NotNull Provider<CommandManager<CommandSource>> manager;
	private final @NotNull Provider<Commands> commands;
	private final @NotNull LanguageCommand language;
	private final @NotNull PublishCommand publish;
	private final @NotNull ReloadCommand reload;
	private final CommandDefinitionAdapter adapter = new CommandDefinitionAdapter();

	@Override
	public @NotNull StartupPhase phase() {
		return StartupPhase.CONNECTIONS;
	}

	@Override
	public void initialize() {
		CommandManager<CommandSource> manager = this.manager.get();

		register(manager, "language", List.of(), builder -> language.build(builder));
		register(manager, "publish", List.of(ROOT), builder -> publish.build(builder));
		register(manager, "reload", List.of(ROOT), builder -> reload.build(builder));
	}

	@Override
	public void shutdown() {
	}

	// Commandant gives a root command what its definition says: every alias, the permission and the usage. A subcommand of
	// /intercept is named after its first alias and takes its permission here.
	private void register(
			CommandManager<CommandSource> manager,
			String id,
			List<String> parents,
			Function<Command.Builder<CommandSource>, Command.Builder<CommandSource>> body
	) {
		CommandDefinition definition = commands.get().get(id);
		if (!definition.isEnabled()) return;

		String name = definition.getAliases().isEmpty() ? id : definition.getAliases().getFirst();
		Command.Builder<CommandSource> builder = parents.isEmpty()
				? manager.commandBuilder(name)
				: manager.commandBuilder(parents.getFirst()).literal(name);
		builder = body.apply(builder.meta(CommandantKeys.DEFINITION_ID, id));
		if (parents.isEmpty()) {
			Commandant.process(builder.build(), manager).withDefinition(definition, adapter).register();
			return;
		}

		if (!definition.getPermission().isEmpty()) builder = builder.permission(definition.getPermission());
		manager.command(builder);
	}
}
