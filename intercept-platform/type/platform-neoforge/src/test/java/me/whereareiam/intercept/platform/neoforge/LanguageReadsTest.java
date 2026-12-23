package me.whereareiam.intercept.platform.neoforge;

import me.whereareiam.intercept.language.InMemoryLanguageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LanguageReadsTest {
	private static final UUID ALICE = UUID.randomUUID();

	private final InMemoryLanguageService languages = new InMemoryLanguageService(Locale.ENGLISH);
	// The reads that were handed to the readers' threads and wait there until the test runs them.
	private final Queue<Runnable> waiting = new ArrayDeque<>();

	private LanguageReads<String> reads;

	@BeforeEach
	void start() {
		Logger logger = Logger.getAnonymousLogger();
		logger.setUseParentHandlers(false);
		reads = new LanguageReads<>(languages, waiting::add, logger);
	}

	@Test
	void aChoiceIsReadOnAnotherThreadThanTheOneThatAsks() {
		assertFalse(reads.isRead("connection", ALICE));

		assertLoaded();
	}

	@Test
	void aLoginGoesOnOnceTheChoiceIsRead() {
		reads.isRead("connection", ALICE);

		runReads();

		assertTrue(reads.isRead("connection", ALICE));
		assertLoaded(ALICE);
	}

	@Test
	void aChoiceIsReadOnceForAConnection() {
		reads.isRead("connection", ALICE);
		reads.isRead("connection", ALICE);
		runReads();
		reads.isRead("connection", ALICE);
		runReads();

		assertLoaded(ALICE);
	}

	@Test
	void aLoginGoesOnWhenTheChoiceCannotBeRead() {
		failNextRead();
		reads.isRead("connection", ALICE);

		runReads();

		assertTrue(reads.isRead("connection", ALICE));
	}

	@Test
	void aChoiceIsUnloadedOnceItsConnectionHasEnded() {
		reads.isRead("connection", ALICE);
		runReads();
		assertLoaded(ALICE);

		reads.end("connection");
		reads.end("connection");

		assertLoaded();
	}

	@Test
	void theEndOfAnOldConnectionLeavesTheNewOne() {
		reads.isRead("old", ALICE);
		reads.isRead("new", ALICE);
		runReads();
		assertLoaded(ALICE, ALICE);

		reads.end("old");

		assertLoaded(ALICE);
		assertTrue(reads.isRead("new", ALICE));
	}

	@Test
	void aPlayerWhoLeavesDuringTheReadIsUnloadedAfterIt() {
		List<UUID> duringTheRead = new ArrayList<>();
		languages.duringNextLoad(() -> duringTheRead.addAll(languages.getLoaded()));
		reads.isRead("connection", ALICE);

		reads.end("connection");
		runReads();

		assertEquals(List.of(ALICE), duringTheRead);
		assertLoaded();
	}

	@Test
	void aChoiceThatCannotBeReadIsUnloadedAllTheSame() {
		failNextRead();
		reads.isRead("connection", ALICE);
		runReads();
		assertLoaded(ALICE);

		reads.end("connection");

		assertLoaded();
	}

	@Test
	void aConnectionWithoutALoginEndsWithoutEffect() {
		reads.end("connection");

		assertLoaded();
	}

	private void failNextRead() {
		languages.duringNextLoad(() -> {
			throw new IllegalStateException("The database is down");
		});
	}

	// A player is here once for each connection their choice is loaded for.
	private void assertLoaded(UUID... players) {
		assertEquals(List.of(players), languages.getLoaded());
	}

	private void runReads() {
		while (!waiting.isEmpty()) waiting.remove().run();
	}
}
