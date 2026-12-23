package me.whereareiam.intercept.integration.placeholderapi;

import me.whereareiam.intercept.language.InMemoryLanguageService;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InterceptExpansionTest {
	private final UUID uniqueId = UUID.randomUUID();
	private final InMemoryLanguageService languages = new InMemoryLanguageService(Locale.ENGLISH, Locale.GERMAN);
	private final InterceptExpansion expansion = new InterceptExpansion(languages);

	@Mock
	private Player player;
	@Mock
	private OfflinePlayer offline;

	@BeforeEach
	void join() {
		when(player.getUniqueId()).thenReturn(uniqueId);
	}

	@Test
	void thePlaceholdersShowTheLanguageAPlayerSees() {
		assertEquals("en", expansion.onRequest(player, "language"));
		assertEquals("English", expansion.onRequest(player, "language_name"));

		languages.choose(uniqueId, Locale.GERMAN);

		assertEquals("de", expansion.onRequest(player, "language"));
		assertEquals("Deutsch", expansion.onRequest(player, "language_name"));
	}

	@Test
	void anUnknownPlaceholderAndAPlayerWhoIsNotHereShowNothing() {
		assertNull(expansion.onRequest(player, "languages"));
		assertNull(expansion.onRequest(offline, "language"));
		assertNull(expansion.onRequest(null, "language"));
	}
}
