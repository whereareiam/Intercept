package me.whereareiam.intercept.interception.common.outgoing;

import me.whereareiam.intercept.interception.TextForm;
import me.whereareiam.intercept.interception.type.Surface;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;

import static me.whereareiam.intercept.interception.type.Surface.ACTION_BAR;
import static me.whereareiam.intercept.interception.type.Surface.CHAT;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * The texts are lists, which compare by value and can change after they were sent, as the game's texts do.
 */
class RecentTextsTest {
	private final AtomicLong clock = new AtomicLong(Long.MAX_VALUE - 1);
	private final RecentTexts<List<String>> recent = new RecentTexts<>(clock::get);
	private final TextForm<List<String>> lines = new Lines();

	@Test
	void anEqualTextMadeForAnotherReceiverIsTheSameText() {
		SentText<List<String>> first = find(CHAT, text("joined"));

		assertSame(first, find(CHAT, text("joined")));
		assertNotSame(first, find(CHAT, text("left")));
	}

	@Test
	void aTextOnAnotherSurfaceIsAnotherText() {
		List<String> text = text("joined");

		assertNotSame(find(CHAT, text), find(ACTION_BAR, text));
	}

	@Test
	void aTextInAnotherFormIsAnotherText() {
		List<String> text = text("joined");

		assertNotSame(recent.find(CHAT, text, lines), recent.find(CHAT, text, new Lines()));
	}

	@Test
	void aTextChangedAfterItWasSentIsAnotherText() {
		List<String> text = text("3 seconds left");
		SentText<List<String>> first = find(CHAT, text);

		text.set(0, "2 seconds left");

		assertNotSame(first, find(CHAT, text));
	}

	@Test
	void aTextIsForgottenATickAfterItsFirstReceiver() {
		SentText<List<String>> first = find(CHAT, text("joined"));

		clock.addAndGet(RecentTexts.LIFETIME - 1);
		assertSame(first, find(CHAT, text("joined")));

		clock.addAndGet(1);
		assertNotSame(first, find(CHAT, text("joined")));
	}

	@Test
	void onlyTheNewestTextsAreKept() {
		SentText<List<String>> oldest = find(CHAT, text("oldest"));
		SentText<List<String>> second = find(CHAT, text("second"));
		for (int number = 2; number <= RecentTexts.LIMIT; number++) find(CHAT, text("text " + number));

		assertSame(second, find(CHAT, text("second")));
		assertNotSame(oldest, find(CHAT, text("oldest")));
	}

	private SentText<List<String>> find(Surface surface, List<String> text) {
		return recent.find(surface, text, lines);
	}

	private static List<String> text(String line) {
		return new ArrayList<>(List.of(line));
	}

	/**
	 * A form of the lists, equal only to itself. Finding a text takes no step of it.
	 */
	private static final class Lines implements TextForm<List<String>> {
		@Override
		public @NotNull Component read(@NotNull List<String> text) {
			throw new UnsupportedOperationException();
		}

		@Override
		public @NotNull Component render(@NotNull Component text, @NotNull Locale language) {
			throw new UnsupportedOperationException();
		}

		@Override
		public @NotNull List<String> write(@NotNull Component text) {
			throw new UnsupportedOperationException();
		}
	}
}
