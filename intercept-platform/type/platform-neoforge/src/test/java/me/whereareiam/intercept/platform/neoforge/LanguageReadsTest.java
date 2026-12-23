package me.whereareiam.intercept.platform.neoforge;

import me.whereareiam.intercept.language.LanguageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class LanguageReadsTest {
	private static final UUID ALICE = UUID.randomUUID();

	@Mock
	private LanguageService languages;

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

		verifyNoInteractions(languages);
	}

	@Test
	void aLoginGoesOnOnceTheChoiceIsRead() {
		reads.isRead("connection", ALICE);

		runReads();

		assertTrue(reads.isRead("connection", ALICE));
		verify(languages).load(ALICE);
	}

	@Test
	void aChoiceIsReadOnceForAConnection() {
		reads.isRead("connection", ALICE);
		reads.isRead("connection", ALICE);
		runReads();
		reads.isRead("connection", ALICE);
		runReads();

		verify(languages).load(ALICE);
	}

	@Test
	void aLoginGoesOnWhenTheChoiceCannotBeRead() {
		doThrow(new IllegalStateException("The database is down")).when(languages).load(ALICE);
		reads.isRead("connection", ALICE);

		runReads();

		assertTrue(reads.isRead("connection", ALICE));
	}

	@Test
	void aChoiceIsUnloadedOnceItsConnectionHasEnded() {
		reads.isRead("connection", ALICE);
		runReads();
		verify(languages, never()).unload(ALICE);

		reads.end("connection");
		reads.end("connection");

		verify(languages).unload(ALICE);
	}

	@Test
	void theEndOfAnOldConnectionLeavesTheNewOne() {
		reads.isRead("old", ALICE);
		reads.isRead("new", ALICE);
		runReads();

		reads.end("old");

		verify(languages, times(2)).load(ALICE);
		verify(languages).unload(ALICE);
		assertTrue(reads.isRead("new", ALICE));
	}

	@Test
	void aPlayerWhoLeavesDuringTheReadIsUnloadedAfterIt() {
		reads.isRead("connection", ALICE);

		reads.end("connection");
		verify(languages, never()).unload(ALICE);
		runReads();

		InOrder order = inOrder(languages);
		order.verify(languages).load(ALICE);
		order.verify(languages).unload(ALICE);
	}

	@Test
	void aChoiceThatCannotBeReadIsUnloadedAllTheSame() {
		doThrow(new IllegalStateException("The database is down")).when(languages).load(ALICE);
		reads.isRead("connection", ALICE);
		runReads();

		reads.end("connection");

		verify(languages).unload(ALICE);
	}

	@Test
	void aConnectionWithoutALoginEndsWithoutEffect() {
		reads.end("connection");

		verifyNoInteractions(languages);
	}

	private void runReads() {
		while (!waiting.isEmpty()) waiting.remove().run();
	}
}
