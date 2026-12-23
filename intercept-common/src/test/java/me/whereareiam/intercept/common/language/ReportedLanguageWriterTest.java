package me.whereareiam.intercept.common.language;

import me.whereareiam.intercept.language.InMemoryLanguageStore;
import me.whereareiam.intercept.language.InMemoryLanguageStore.Report;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(10)
class ReportedLanguageWriterTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final UUID BOB = UUID.randomUUID();

	private final InMemoryLanguageStore store = new InMemoryLanguageStore();
	private final BlockingQueue<LogRecord> warnings = new LinkedBlockingQueue<>();
	private final ReportedLanguageWriter writer = new ReportedLanguageWriter(store, logger());
	private final Semaphore asked = new Semaphore(0);
	private final Semaphore answers = new Semaphore(0);

	@BeforeEach
	void start() {
		writer.initialize();
	}

	@AfterEach
	void stop() {
		answers.release();
		writer.shutdown();
	}

	@Test
	void whoReportsALanguageDoesNotWaitForTheDatabase() throws Exception {
		slowDownTheNextWrite();
		writer.write(ALICE, Locale.GERMAN);
		assertTrue(store.getReports().isEmpty());

		answers.release();
		assertEquals(new Report(ALICE, Locale.GERMAN), store.getReports().take());
	}

	@Test
	void onlyTheNewestOfTheLanguagesThatWaitIsStored() throws Exception {
		slowDownTheNextWrite();
		writer.write(BOB, Locale.FRENCH);
		asked.acquire();
		writer.write(ALICE, Locale.ENGLISH);
		writer.write(ALICE, Locale.FRENCH);
		writer.write(ALICE, Locale.GERMAN);

		answers.release();
		assertEquals(new Report(BOB, Locale.FRENCH), store.getReports().take());
		assertEquals(new Report(ALICE, Locale.GERMAN), store.getReports().take());

		writer.shutdown();
		assertTrue(store.getReports().isEmpty());
	}

	@Test
	void aLanguageThatCannotBeStoredIsLoggedAndTheNextOneIsStored() throws Exception {
		store.duringNextReport(() -> {
			throw new IllegalStateException("The database is down");
		});

		writer.write(ALICE, Locale.GERMAN);
		assertEquals("The database is down", warnings.take().getThrown().getCause().getMessage());

		writer.write(ALICE, Locale.FRENCH);
		assertEquals(new Report(ALICE, Locale.FRENCH), store.getReports().take());
	}

	@Test
	void theWriteUnderWayEndsBeforeInterceptHasStopped() throws Exception {
		slowDownTheNextWrite();
		writer.write(ALICE, Locale.GERMAN);
		asked.acquire();

		Thread stopping = Thread.ofPlatform().start(writer::shutdown);
		awaitThatItWaits(stopping);
		answers.release();
		stopping.join();

		assertEquals(List.of(new Report(ALICE, Locale.GERMAN)), List.copyOf(store.getReports()));
	}

	// The database takes its time: the write waits until the test lets it answer.
	private void slowDownTheNextWrite() {
		store.duringNextReport(() -> {
			asked.release();
			answers.acquireUninterruptibly();
		});
	}

	// A thread that ends instead has not waited for the write.
	private static void awaitThatItWaits(Thread stopping) throws InterruptedException {
		while (stopping.getState() != Thread.State.TIMED_WAITING)
			assertFalse(stopping.join(Duration.ofMillis(1)), "It stopped while a language was being stored");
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
}
