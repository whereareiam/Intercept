package me.whereareiam.intercept.interception.library;

import me.whereareiam.intercept.interception.MessageInterceptor;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.intercept.message.MessageService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static me.whereareiam.intercept.interception.Surface.CHAT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Sends strings to players who see English or German. The clock stands still, so only what the messages themselves do
 * ends the sharing of a text.
 */
@ExtendWith(MockitoExtension.class)
@Timeout(30)
class OutgoingMessagesTest {
	private static final int RECEIVERS = 200;

	private final Strings strings = new Strings();
	private final AtomicInteger intercepted = new AtomicInteger();
	private final List<String> warnings = new ArrayList<>();

	private volatile String catalog = "old";
	private MessageInterceptor interceptor = (surface, message, language) -> null;

	@Mock
	private LanguageService languages;
	@Mock
	private MessageService service;

	private OutgoingMessages<String> messages;
	private Runnable change;

	@BeforeEach
	void create() {
		messages = new OutgoingMessages<>((surface, message, language) -> {
			intercepted.incrementAndGet();
			return interceptor.intercept(surface, message, language);
		}, languages, service, logger(), () -> 0);

		ArgumentCaptor<Runnable> listener = ArgumentCaptor.forClass(Runnable.class);
		verify(service).onChange(listener.capture());
		change = listener.getValue();
	}

	@Test
	void aBroadcastIsReadOnceAndTranslatedOncePerLanguage() {
		broadcast("joined");

		assertEquals(1, strings.reads.get());
		assertEquals(2, strings.renders.get());
		assertEquals(2, intercepted.get());
		assertEquals(2, strings.writes.get());
	}

	@Test
	void aBroadcastWithNothingToTranslateIsTriedOncePerLanguageAndSentAsItIs() {
		strings.keys = false;

		broadcastAsItIs("joined");

		assertEquals(1, strings.reads.get());
		assertEquals(2, intercepted.get());
		assertEquals(0, strings.writes.get());
	}

	@Test
	void aBroadcastAfterAChangeOfTheMessagesHasTheNewTexts() {
		broadcast("joined");

		catalog = "new";
		change.run();
		broadcast("joined");

		assertEquals(2, strings.reads.get());
		assertEquals(4, strings.renders.get());
	}

	@Test
	void aTranslationStartedBeforeAChangeIsNotUsedAfterIt() throws Exception {
		try (ExecutorService sender = Executors.newSingleThreadExecutor()) {
			Pause pause = strings.pauseNextRender();
			Future<String> before = sender.submit(() -> translate("joined", Locale.GERMAN));
			pause.reached.await();

			catalog = "new";
			change.run();
			pause.over.countDown();

			assertEquals("de old joined", before.get());
			assertEquals("de new joined", translate("joined", Locale.GERMAN));
		}
	}

	@Test
	void severalThreadsAtOnceGetTheirReceiversTextsAndShareTheWork() throws Exception {
		int threads = 8;
		int broadcasts = 50;
		CyclicBarrier start = new CyclicBarrier(threads);
		try (ExecutorService senders = Executors.newFixedThreadPool(threads)) {
			List<Future<?>> sending = new ArrayList<>();
			for (int thread = 0; thread < threads; thread++) {
				sending.add(senders.submit(() -> {
					start.await();
					for (int number = 0; number < broadcasts; number++) broadcast("joined " + number);
					return null;
				}));
			}

			for (Future<?> sent : sending) sent.get();
		}

		assertTrue(strings.reads.get() <= threads * broadcasts, "read " + strings.reads);
		assertTrue(strings.renders.get() <= 2 * threads * broadcasts, "rendered " + strings.renders);
	}

	@Test
	void aThreadNeverWaitsForAnotherAndBothSendTheSameResult() throws Exception {
		try (ExecutorService sender = Executors.newSingleThreadExecutor()) {
			Pause pause = strings.pauseNextRender();
			Future<String> slow = sender.submit(() -> translate("joined", Locale.GERMAN));
			pause.reached.await();

			String quick = translate("joined", Locale.GERMAN);
			pause.over.countDown();

			assertEquals("de old joined", quick);
			assertSame(quick, slow.get());
		}
	}

	@Test
	void aBrokenRuleNeverDropsABroadcastAndIsReportedOncePerLanguage() {
		interceptor = (surface, message, language) -> {
			throw new IllegalStateException("broken rule");
		};

		broadcast("joined");

		assertEquals(2, warnings.size());
	}

	@Test
	void aTextThatCannotBeReadIsSentAsItIsAndReportedOncePerLanguage() {
		strings.readable = false;

		broadcastAsItIs("joined");

		assertEquals(2, warnings.size());
	}

	@Test
	void aTextWhoseTranslationCannotBeWrittenIsSentAsItIsAndReportedOncePerLanguage() {
		strings.writable = false;

		broadcastAsItIs("joined");

		assertEquals(2, warnings.size());
	}

	@Test
	void aReceiverSeesTheLanguageTheServiceKnowsAndTheDefaultBeforeTheyAreKnown() {
		UUID receiver = UUID.randomUUID();
		when(languages.effective(receiver)).thenReturn(Locale.GERMAN);
		when(languages.defaultLanguage()).thenReturn(Locale.ITALIAN);

		assertEquals(Locale.GERMAN, messages.language(receiver));
		assertEquals(Locale.ITALIAN, messages.language(null));
	}

	private void broadcast(String text) {
		String now = catalog;
		for (int receiver = 0; receiver < RECEIVERS; receiver++) {
			Locale language = language(receiver);
			assertEquals(language.toLanguageTag() + " " + now + " " + text, translate(text, language));
		}
	}

	private void broadcastAsItIs(String text) {
		for (int receiver = 0; receiver < RECEIVERS; receiver++) assertNull(translate(text, language(receiver)));
	}

	private String translate(String text, Locale language) {
		return messages.translate(CHAT, text, strings, language);
	}

	private static Locale language(int receiver) {
		return receiver % 2 == 0 ? Locale.ENGLISH : Locale.GERMAN;
	}

	private Logger logger() {
		Logger logger = Logger.getAnonymousLogger();
		logger.setUseParentHandlers(false);
		logger.addHandler(new Handler() {
			@Override
			public void publish(LogRecord record) {
				warnings.add(record.getMessage());
			}

			@Override
			public void flush() {
			}

			@Override
			public void close() {
			}
		});

		return logger;
	}

	/**
	 * Texts that are strings. Each holds a key, which renders as the language, the catalog in use and the text, and
	 * every step is counted.
	 */
	private final class Strings implements TextForm<String> {
		private final AtomicInteger reads = new AtomicInteger();
		private final AtomicInteger renders = new AtomicInteger();
		private final AtomicInteger writes = new AtomicInteger();

		private volatile boolean keys = true;
		private volatile boolean readable = true;
		private volatile boolean writable = true;
		private volatile Pause pause;

		private Pause pauseNextRender() {
			pause = new Pause();
			return pause;
		}

		@Override
		public @NotNull Component read(@NotNull String text) {
			if (!readable) throw new IllegalStateException("not a text");

			reads.incrementAndGet();
			return Component.text(text);
		}

		@Override
		public @NotNull Component render(@NotNull Component text, @NotNull Locale language) {
			renders.incrementAndGet();
			if (!keys) return text;

			Component rendered = Component.text(language.toLanguageTag() + " " + catalog + " " + plain(text));
			Pause current = pause;
			pause = null;
			if (current != null) current.await();

			return rendered;
		}

		@Override
		public @NotNull String write(@NotNull Component text) {
			if (!writable) throw new IllegalStateException("not a text");

			writes.incrementAndGet();
			return plain(text);
		}

		private static String plain(Component text) {
			return PlainTextComponentSerializer.plainText().serialize(text);
		}
	}

	/**
	 * Holds one thread in the middle of its translation until the test lets it go on.
	 */
	private static final class Pause {
		private final CountDownLatch reached = new CountDownLatch(1);
		private final CountDownLatch over = new CountDownLatch(1);

		private void await() {
			reached.countDown();
			try {
				over.await();
			} catch (InterruptedException exception) {
				throw new IllegalStateException(exception);
			}
		}
	}
}
