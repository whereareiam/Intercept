package me.whereareiam.intercept.common.language;

import me.whereareiam.intercept.persistence.LanguageStore;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(10)
class ReportedLanguageWriterTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final UUID BOB = UUID.randomUUID();

	private final SlowStore store = new SlowStore();
	private final BlockingQueue<LogRecord> warnings = new LinkedBlockingQueue<>();
	private final ReportedLanguageWriter writer = new ReportedLanguageWriter(store, logger());

	@BeforeEach
	void start() {
		writer.initialize();
	}

	@AfterEach
	void stop() {
		store.answers.release(100);
		writer.shutdown();
	}

	@Test
	void whoReportsALanguageDoesNotWaitForTheDatabase() throws Exception {
		writer.write(ALICE, Locale.GERMAN);
		assertTrue(store.stored.isEmpty());

		store.answers.release();
		assertEquals(ALICE + " de", store.stored.take());
	}

	@Test
	void onlyTheNewestOfTheLanguagesThatWaitIsStored() throws Exception {
		writer.write(BOB, Locale.FRENCH);
		store.asked.acquire();
		writer.write(ALICE, Locale.ENGLISH);
		writer.write(ALICE, Locale.FRENCH);
		writer.write(ALICE, Locale.GERMAN);

		store.answers.release(4);
		assertEquals(BOB + " fr", store.stored.take());
		assertEquals(ALICE + " de", store.stored.take());

		writer.shutdown();
		assertTrue(store.stored.isEmpty());
	}

	@Test
	void aLanguageThatCannotBeStoredIsLoggedAndTheNextOneIsStored() throws Exception {
		store.failures.add(new IllegalStateException("The database is down"));
		store.answers.release(2);

		writer.write(ALICE, Locale.GERMAN);
		assertEquals("The database is down", warnings.take().getThrown().getCause().getMessage());

		writer.write(ALICE, Locale.FRENCH);
		assertEquals(ALICE + " fr", store.stored.take());
	}

	@Test
	void theWriteUnderWayEndsBeforeInterceptHasStopped() throws Exception {
		writer.write(ALICE, Locale.GERMAN);
		store.asked.acquire();
		Thread.ofVirtual().start(() -> {
			pause();
			store.answers.release();
		});

		writer.shutdown();

		assertEquals(List.of(ALICE + " de"), new ArrayList<>(store.stored));
	}

	private static void pause() {
		try {
			Thread.sleep(50);
		} catch (InterruptedException interruption) {
			Thread.currentThread().interrupt();
		}
	}

	private Logger logger() {
		Logger logger = Logger.getAnonymousLogger();
		logger.setUseParentHandlers(false);
		logger.addHandler(new Handler() {
			@Override
			public void publish(LogRecord entry) {
				warnings.add(entry);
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
	 * A database that takes its time: every write waits until the test lets it answer.
	 */
	private static final class SlowStore implements LanguageStore {
		private final BlockingQueue<String> stored = new LinkedBlockingQueue<>();
		private final BlockingQueue<RuntimeException> failures = new LinkedBlockingQueue<>();
		private final Semaphore asked = new Semaphore(0);
		private final Semaphore answers = new Semaphore(0);

		@Override
		public void saveReported(@NotNull UUID uniqueId, @NotNull Locale language) {
			asked.release();
			answers.acquireUninterruptibly();

			RuntimeException failure = failures.poll();
			if (failure != null) throw failure;

			stored.add(uniqueId + " " + language.toLanguageTag());
		}

		@Override
		public @NotNull Stored find(@NotNull UUID uniqueId) {
			throw new UnsupportedOperationException();
		}

		@Override
		public void saveChoice(@NotNull UUID uniqueId, @NotNull Locale language) {
			throw new UnsupportedOperationException();
		}

		@Override
		public void deleteChoice(@NotNull UUID uniqueId) {
			throw new UnsupportedOperationException();
		}
	}
}
