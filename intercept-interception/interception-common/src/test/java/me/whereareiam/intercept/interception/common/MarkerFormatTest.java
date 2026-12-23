package me.whereareiam.intercept.interception.common;

import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.Test;

import java.util.regex.Matcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarkerFormatTest {
	@Test
	void theDefaultShapeFindsAMarkerWithQuotedAndBareValues() {
		Message message = read(MarkerFormat.of("<lang>"), "Before <lang key=\"essentials.motd\" player=Alice note=\"a > b\"> after");

		assertEquals(Message.of("essentials.motd").with("player", "Alice").with("note", "a > b"), message);
	}

	@Test
	void anotherShapeFindsOnlyItsOwnMarkers() {
		MarkerFormat brackets = MarkerFormat.of("[t]");

		assertEquals(Message.of("a.b"), read(brackets, "[t key=a.b]"));
		assertFalse(brackets.getPattern().matcher("<lang key=a.b>").find());
	}

	@Test
	void aMarkerWithoutAKeyAsksForNothing() {
		assertNull(read(MarkerFormat.of("<lang>"), "<lang player=Alice>"));
		assertNull(read(MarkerFormat.of("<lang>"), "<lang key=\"\" player=Alice>"));
	}

	@Test
	void aShapeNeedsThreeCharacters() {
		assertThrows(IllegalArgumentException.class, () -> MarkerFormat.of("<>"));
	}

	private static Message read(MarkerFormat format, String text) {
		Matcher marker = format.getPattern().matcher(text);
		assertTrue(marker.find());

		return format.read(marker);
	}
}
