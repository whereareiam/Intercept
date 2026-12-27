package me.whereareiam.intercept.adapter.command;

import me.whereareiam.intercept.adapter.command.definition.Commands;
import me.whereareiam.intercept.adapter.command.executor.LanguageCommand;
import me.whereareiam.intercept.adapter.command.executor.PublishCommand;
import me.whereareiam.intercept.adapter.command.executor.ReloadCommand;
import me.whereareiam.intercept.adapter.command.message.GeneratedInterceptMessages;
import me.whereareiam.intercept.adapter.command.message.InterceptMessages;
import me.whereareiam.intercept.exception.StoreException;
import me.whereareiam.intercept.language.InMemoryLanguageService;
import me.whereareiam.intercept.message.PlainTranslationService;
import me.whereareiam.intercept.message.RecordingMessageService;
import me.whereareiam.intercept.message.model.PublishResult;
import me.whereareiam.intercept.replication.RecordingReplicationService;
import me.whereareiam.intercept.replication.model.ReloadRequested;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.internal.CommandRegistrationHandler;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletionException;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InterceptCommandsTest {
	private final Commands commands = new Commands();
	private final InMemoryLanguageService languages = new InMemoryLanguageService(Locale.ENGLISH, Locale.GERMAN);
	private final RecordingMessageService messages = new RecordingMessageService();
	private final RecordingReplicationService replication = new RecordingReplicationService();
	private final RecordingSource player = RecordingSource.player();

	private final CommandManager<CommandSource> manager = new CommandManager<>(
			ExecutionCoordinator.simpleCoordinator(),
			CommandRegistrationHandler.nullCommandRegistrationHandler()
	) {
		@Override
		public boolean hasPermission(@NotNull CommandSource source, @NotNull String permission) {
			return source.hasPermission(permission);
		}
	};

	@Test
	void aChosenLanguageIsAnsweredInThatLanguage() {
		register();

		run(player, "language de");

		assertEquals(Optional.of(Locale.GERMAN), languages.chosen(player.uniqueId()));
		assertEquals(List.of(answer("de", "language", "intercept.language.chosen language=Deutsch")), player.getReplies());
	}

	@Test
	void aResetGoesBackToTheClientsLanguage() {
		register();
		languages.choose(player.uniqueId(), Locale.GERMAN);

		run(player, "lang reset");

		assertEquals(Optional.empty(), languages.chosen(player.uniqueId()));
		assertEquals(List.of(language("intercept.language.reset")), player.getReplies());
	}

	@Test
	void aLanguageThatIsNotAvailableIsAnsweredWithTheOnesThatAre() {
		register();

		run(player, "language fr");

		assertEquals(List.of(language("intercept.language.unavailable language=fr languages=de, en")), player.getReplies());
	}

	@Test
	void theConsoleHasNoLanguageToChoose() {
		register();
		RecordingSource console = RecordingSource.console();

		run(console, "language de");

		assertEquals(List.of(language("intercept.language.players-only")), console.getReplies());
	}

	@Test
	void aPublicationIsAnsweredWithWhatItChanged() {
		register();

		run(player, "intercept publish");
		messages.setResult(new PublishResult(7, 3, 1, 2));
		run(player, "intercept publish");

		assertEquals(List.of("Alice", "Alice"), messages.getAuthors());
		assertEquals(List.of(
				translations("intercept.publish.nothing"),
				translations("intercept.publish.done revision=7 changed=3 removed=1 rules=2")
		), player.getReplies());
	}

	@Test
	void aPublicationThatFailsIsAnsweredWithTheReason() {
		register();
		messages.setFailure(new StoreException("Cannot write the shared messages: down", new IllegalStateException("down")));

		run(player, "intercept publish");

		assertEquals(
				List.of(translations("intercept.publish.failed reason=Cannot write the shared messages: down")),
				player.getReplies()
		);
	}

	@Test
	void aReloadReachesTheOtherServersOnlyWhenAsked() {
		register();

		run(player, "intercept reload");
		assertEquals(List.of(), replication.getPublished());

		run(player, "intercept reload --everywhere");
		assertEquals(List.of(new ReloadRequested()), replication.getPublished());

		assertEquals(2, messages.getReloads());
		assertEquals(List.of(translations("intercept.reload.done"), translations("intercept.reload.everywhere")), player.getReplies());
	}

	@Test
	void theFileRenamesACommandAndTurnsOneOff() {
		commands.get("language").setAliases(List.of("sprache"));
		commands.get("publish").setEnabled(false);
		register();

		run(player, "sprache de");

		assertEquals(Optional.of(Locale.GERMAN), languages.chosen(player.uniqueId()));
		assertThrows(CompletionException.class, () -> run(player, "language en"));
		assertThrows(CompletionException.class, () -> run(player, "intercept publish"));
	}

	@Test
	void aCommandAsksForThePermissionTheFileNames() {
		commands.get("language").setPermission("network.language");
		register();
		player.takeAway("network.language");
		player.takeAway("intercept.command.publish");

		assertThrows(CompletionException.class, () -> run(player, "language de"));
		assertThrows(CompletionException.class, () -> run(player, "intercept publish"));
		run(player, "intercept reload");

		assertEquals(Optional.empty(), languages.chosen(player.uniqueId()));
		assertEquals(List.of(), messages.getAuthors());
		assertEquals(1, messages.getReloads());
	}

	private static String language(String text) {
		return answer("en", "language", text);
	}

	private static String translations(String text) {
		return answer("en", "translations", text);
	}

	private static String answer(String language, String topic, String text) {
		return "[" + language + " intercept.answer topic=[intercept.topic." + topic + "] text=[" + text + "]]";
	}

	private void register() {
		InterceptMessages texts = new GeneratedInterceptMessages();
		Replies replies = new Replies(languages, new PlainTranslationService(), texts);

		new InterceptCommands(
				() -> manager,
				() -> commands,
				new LanguageCommand(languages, replies, texts),
				new PublishCommand(messages, replies, texts, Logger.getAnonymousLogger()),
				new ReloadCommand(messages, replication, replies, texts)
		).initialize();
	}

	private void run(CommandSource source, String command) {
		manager.commandExecutor().executeCommand(source, command).join();
	}
}
