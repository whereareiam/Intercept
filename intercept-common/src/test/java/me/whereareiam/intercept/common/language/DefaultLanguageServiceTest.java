package me.whereareiam.intercept.common.language;

import me.whereareiam.intercept.common.translation.DefaultTranslationService;
import me.whereareiam.intercept.language.LanguageApplier;
import me.whereareiam.intercept.model.replication.LanguageChosen;
import me.whereareiam.intercept.persistence.LanguageStore;
import me.whereareiam.intercept.persistence.LanguageStore.Stored;
import me.whereareiam.intercept.replication.ReplicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultLanguageServiceTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final Locale ENGLISH = Locale.ENGLISH;
	private static final Locale GERMAN = Locale.GERMAN;
	private static final Locale FRENCH = Locale.FRENCH;

	@Mock
	private LanguageStore store;
	@Mock
	private ReportedLanguageWriter writer;
	@Mock
	private LanguageApplier applier;
	@Mock
	private ReplicationService replication;
	@Mock
	private DefaultTranslationService translations;
	@Captor
	private ArgumentCaptor<Consumer<LanguageChosen>> replicated;

	private DefaultLanguageService languages;

	@BeforeEach
	void start() {
		lenient().when(translations.languages()).thenReturn(Set.of(ENGLISH, GERMAN));
		lenient().when(translations.defaultLanguage()).thenReturn(ENGLISH);
		lenient().when(store.find(ALICE)).thenReturn(Stored.NOTHING);
		languages = new DefaultLanguageService(store, writer, applier, replication, translations);
		languages.initialize();
	}

	@Test
	void aLoadedPlayerHasTheStoredChoice() {
		when(store.find(ALICE)).thenReturn(choice(GERMAN));

		languages.load(ALICE);

		assertChosen(GERMAN);
	}

	@Test
	void aPlayerSeesTheirChoiceOrElseTheirClientsLanguageOrElseTheDefault() {
		languages.load(ALICE);
		assertEquals(ENGLISH, languages.effective(ALICE));

		languages.report(ALICE, FRENCH);
		assertEquals(FRENCH, languages.effective(ALICE));

		languages.choose(ALICE, GERMAN);
		assertEquals(GERMAN, languages.effective(ALICE));

		languages.reset(ALICE);
		assertEquals(FRENCH, languages.effective(ALICE));
	}

	@Test
	void aPlayerSeesTheLanguageOfTheirLastVisitUntilTheirClientReportsOne() {
		when(store.find(ALICE)).thenReturn(new Stored(null, FRENCH));

		languages.load(ALICE);
		assertEquals(FRENCH, languages.effective(ALICE));

		languages.report(ALICE, GERMAN);
		assertEquals(GERMAN, languages.effective(ALICE));
	}

	@Test
	void aReportedLanguageIsStoredOnlyWhenItIsAnotherOne() {
		when(store.find(ALICE)).thenReturn(new Stored(null, FRENCH));
		languages.load(ALICE);

		languages.report(ALICE, FRENCH);
		verifyNoInteractions(writer);

		languages.report(ALICE, GERMAN);
		languages.report(ALICE, GERMAN);
		verify(writer).write(ALICE, GERMAN);
	}

	@Test
	void aLanguageReportedDuringTheReadIsKept() {
		when(store.find(ALICE)).thenAnswer(read -> {
			languages.report(ALICE, GERMAN);
			return new Stored(null, FRENCH);
		});

		languages.load(ALICE);

		assertEquals(GERMAN, languages.effective(ALICE));
	}

	@Test
	void theLanguageOfAPlayerWhoIsElsewhereIsIgnored() {
		languages.report(ALICE, GERMAN);

		assertEquals(ENGLISH, languages.effective(ALICE));
		verifyNoInteractions(writer);
	}

	@Test
	void aPlayerIsForgottenWithTheirConnection() {
		when(store.find(ALICE)).thenReturn(new Stored(GERMAN, FRENCH));
		languages.load(ALICE);

		languages.unload(ALICE);

		assertNothingChosen();
		assertEquals(ENGLISH, languages.effective(ALICE));
	}

	@Test
	void aPlayerWhoJoinsAgainKeepsTheirChoiceWhenTheOldConnectionEnds() {
		when(store.find(ALICE)).thenReturn(choice(GERMAN));
		languages.load(ALICE);
		languages.load(ALICE);

		languages.unload(ALICE);
		assertChosen(GERMAN);

		languages.unload(ALICE);
		assertNothingChosen();
	}

	@Test
	void aPlayerWhoJoinsAgainHasTheChoiceTheyStoredMeanwhile() {
		when(store.find(ALICE)).thenReturn(choice(ENGLISH), choice(GERMAN));

		languages.load(ALICE);
		languages.load(ALICE);

		assertChosen(GERMAN);
	}

	@Test
	void aChoiceFromAnotherInstanceIsKeptWhenItArrivesDuringTheRead() {
		when(store.find(ALICE)).thenAnswer(read -> {
			replicate(GERMAN);
			return choice(ENGLISH);
		});

		languages.load(ALICE);

		assertChosen(GERMAN);
	}

	@Test
	void aResetFromAnotherInstanceIsKeptWhenItArrivesDuringTheRead() {
		when(store.find(ALICE)).thenAnswer(read -> {
			replicate(null);
			return choice(GERMAN);
		});

		languages.load(ALICE);

		assertNothingChosen();
	}

	@Test
	void aChoiceMadeDuringTheReadIsKept() {
		when(store.find(ALICE)).thenAnswer(read -> {
			languages.choose(ALICE, GERMAN);
			return Stored.NOTHING;
		});

		languages.load(ALICE);

		assertChosen(GERMAN);
	}

	@Test
	void aReadThatBeganLaterIsNotReplacedByAnEarlierOne() {
		when(store.find(ALICE)).thenAnswer(earlier -> {
			languages.load(ALICE);
			return choice(ENGLISH);
		}).thenReturn(choice(GERMAN));

		languages.load(ALICE);

		assertChosen(GERMAN);
	}

	@Test
	void aReadThatOutlastsTheConnectionLeavesNothing() {
		when(store.find(ALICE)).thenAnswer(read -> {
			languages.unload(ALICE);
			return choice(GERMAN);
		});

		languages.load(ALICE);

		assertNothingChosen();
	}

	@Test
	void aPlayerWhoseLanguagesCannotBeReadIsFollowedAllTheSame() {
		when(store.find(ALICE)).thenThrow(new IllegalStateException("The database is down"));

		assertThrows(IllegalStateException.class, () -> languages.load(ALICE));
		assertNothingChosen();

		languages.report(ALICE, FRENCH);
		assertEquals(FRENCH, languages.effective(ALICE));

		replicate(GERMAN);
		assertChosen(GERMAN);
		verify(applier).apply(ALICE, GERMAN);
	}

	@Test
	void aChoiceOfAPlayerWhoIsElsewhereIsIgnored() {
		replicate(GERMAN);

		assertNothingChosen();
		verifyNoInteractions(applier);
	}

	@Test
	void aChoiceMadeForAPlayerWhoIsElsewhereIsPassedOnButNotKept() {
		languages.choose(ALICE, GERMAN);

		assertNothingChosen();
		verify(store).saveChoice(ALICE, GERMAN);
		verify(replication).publish(new LanguageChosen(ALICE, GERMAN));
	}

	@Test
	void aChoiceIsStoredAppliedAndReplicated() {
		languages.load(ALICE);

		languages.choose(ALICE, GERMAN);

		assertChosen(GERMAN);
		verify(store).saveChoice(ALICE, GERMAN);
		verify(applier).apply(ALICE, GERMAN);
		verify(replication).publish(new LanguageChosen(ALICE, GERMAN));
	}

	@Test
	void aLanguageThatIsNotOfferedCannotBeChosen() {
		assertThrows(IllegalArgumentException.class, () -> languages.choose(ALICE, FRENCH));

		assertNothingChosen();
		verify(store, never()).saveChoice(any(), any());
	}

	private void replicate(Locale language) {
		verify(replication).subscribe(eq(LanguageChosen.class), replicated.capture());
		replicated.getValue().accept(new LanguageChosen(ALICE, language));
	}

	private static Stored choice(Locale language) {
		return new Stored(language, null);
	}

	private void assertChosen(Locale language) {
		assertEquals(Optional.of(language), languages.chosen(ALICE));
	}

	private void assertNothingChosen() {
		assertEquals(Optional.empty(), languages.chosen(ALICE));
	}
}
