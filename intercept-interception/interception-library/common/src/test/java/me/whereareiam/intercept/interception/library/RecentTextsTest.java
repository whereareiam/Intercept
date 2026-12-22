package me.whereareiam.intercept.interception.library;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static me.whereareiam.intercept.interception.Surface.ACTION_BAR;
import static me.whereareiam.intercept.interception.Surface.CHAT;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * The texts are lists, which compare by value and can change after they were sent, as the game's texts do.
 */
class RecentTextsTest {
	private final AtomicLong clock = new AtomicLong(Long.MAX_VALUE - 1);
	private final RecentTexts<List<String>> recent = new RecentTexts<>(clock::get);

	@Test
	void anEqualTextMadeForAnotherReceiverIsTheSameText() {
		SentText<List<String>> first = recent.find(CHAT, text("joined"));

		assertSame(first, recent.find(CHAT, text("joined")));
		assertNotSame(first, recent.find(CHAT, text("left")));
	}

	@Test
	void aTextOnAnotherSurfaceIsAnotherText() {
		List<String> text = text("joined");

		assertNotSame(recent.find(CHAT, text), recent.find(ACTION_BAR, text));
	}

	@Test
	void aTextChangedAfterItWasSentIsAnotherText() {
		List<String> text = text("3 seconds left");
		SentText<List<String>> first = recent.find(CHAT, text);

		text.set(0, "2 seconds left");

		assertNotSame(first, recent.find(CHAT, text));
	}

	@Test
	void aTextIsForgottenATickAfterItsFirstReceiver() {
		SentText<List<String>> first = recent.find(CHAT, text("joined"));

		clock.addAndGet(RecentTexts.LIFETIME - 1);
		assertSame(first, recent.find(CHAT, text("joined")));

		clock.addAndGet(1);
		assertNotSame(first, recent.find(CHAT, text("joined")));
	}

	@Test
	void onlyTheNewestTextsAreKept() {
		SentText<List<String>> oldest = recent.find(CHAT, text("oldest"));
		SentText<List<String>> second = recent.find(CHAT, text("second"));
		for (int number = 2; number <= RecentTexts.LIMIT; number++) recent.find(CHAT, text("text " + number));

		assertSame(second, recent.find(CHAT, text("second")));
		assertNotSame(oldest, recent.find(CHAT, text("oldest")));
	}

	private static List<String> text(String line) {
		return new ArrayList<>(List.of(line));
	}
}
