package me.whereareiam.intercept.adapter.command.executor;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.adapter.command.CommandSource;
import me.whereareiam.intercept.adapter.command.Replies;
import me.whereareiam.intercept.exception.StoreException;
import me.whereareiam.intercept.message.MessageService;
import me.whereareiam.intercept.message.model.PublishResult;
import me.whereareiam.semantica.Message;
import org.incendo.cloud.Command;
import org.incendo.cloud.context.CommandContext;
import org.jetbrains.annotations.NotNull;

import java.io.UncheckedIOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * {@code /intercept publish} sends the changes in {@code translations/} to every server.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class PublishCommand {
	private final @NotNull MessageService messages;
	private final @NotNull Replies replies;
	private final @Named("intercept") @NotNull Logger logger;

	/**
	 * Adds the command's handler.
	 *
	 * @param builder the command
	 * @return the finished builder
	 */
	public @NotNull Command.Builder<CommandSource> build(@NotNull Command.Builder<CommandSource> builder) {
		return builder.handler(this::execute);
	}

	private void execute(CommandContext<CommandSource> context) {
		CommandSource source = context.sender();
		PublishResult result;
		try {
			result = messages.publish(source.name());
		} catch (StoreException | UncheckedIOException failure) {
			logger.log(Level.WARNING, "Cannot publish", failure);
			replies.send(source, Replies.Topic.TRANSLATIONS, Message.of("intercept.publish.failed").with("reason", failure.getMessage()));
			return;
		}

		if (result.isEmpty()) {
			replies.send(source, Replies.Topic.TRANSLATIONS, Message.of("intercept.publish.nothing"));
			return;
		}

		replies.send(source, Replies.Topic.TRANSLATIONS, Message.of("intercept.publish.done")
				.with("revision", result.getRevision())
				.with("changed", result.getChangedMessages())
				.with("removed", result.getRemovedMessages())
				.with("rules", result.getChangedRules()));
	}
}
