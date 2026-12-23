package me.whereareiam.intercept.interception.type;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SurfaceTest {
	@Test
	void aRuleFileNamesASurfaceInAnyCase() {
		assertEquals(Optional.of(Surface.ACTION_BAR), Surface.of("action-bar"));
		assertEquals(Optional.of(Surface.ACTION_BAR), Surface.of("ACTION_BAR"));
		assertEquals(Optional.of(Surface.KICK), Surface.of("Kick"));
	}

	@Test
	void anotherWordNamesNone() {
		assertEquals(Optional.empty(), Surface.of("title"));
		assertEquals(Optional.empty(), Surface.of(""));
	}
}
