package me.whereareiam.intercept.common.language;

import me.whereareiam.intercept.config.Settings;
import me.whereareiam.intercept.language.InMemoryLanguageStore;
import me.whereareiam.intercept.language.InMemoryLanguageStore.Report;
import me.whereareiam.intercept.language.model.StoredLanguages;
import me.whereareiam.intercept.replication.RecordingReplicationService;
import me.whereareiam.intercept.replication.model.LanguageChosen;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Timeout(10)
class DefaultLanguageServiceTest {
	private static final UUID ALICE = UUID.randomUUID();
	private static final UUID BOB = UUID.randomUUID();
	private static final Locale ENGLISH = Locale.ENGLISH;
	private static final Locale GERMAN = Locale.GERMAN;
	private static final Locale FRENCH = Locale.FRENCH;

	private final InMemoryLanguageStore store = new InMemoryLanguageStore();
	private final ReportedLanguageWriter writer = new ReportedLanguageWriter(store, Logger.getAnonymousLogger());
	private final RecordingReplicationService replication = new RecordingReplicationService();
	private final Map<UUID, Locale> applied = new HashMap<>();
	private final Settings settings = new Settings();
	private final DefaultLanguageService languages = new DefaultLanguageService(
			store,
			writer,
			applied::put,
			replication,
			new ConfiguredLanguages(() -> settings)
	);

	@BeforeEach
	void start() {
		settings.setDefaultLanguage("en");
		settings.setLanguages(List.of("en", "de"));

		writer.initialize();
		languages.initialize();
	}

	@AfterEach
	void stop() {
		languages.shutdown();
		writer.shutdown();
	}

	@Test
	void aLoadedPlayerHasTheStoredChoice() {
		store.saveChoice(ALICE, GERMAN);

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
		store.saveReported(ALICE, FRENCH);

		languages.load(ALICE);
		assertEquals(FRENCH, languages.effective(ALICE));

		languages.report(ALICE, GERMAN);
		assertEquals(GERMAN, languages.effective(ALICE));
	}

	@Test
	void aClientsLanguageThatCannotBeReadCountsAsNoneAlsoOnTheNextVisit() throws Exception {
		store.saveReported(ALICE, FRENCH);
		store.getReports().clear();
		languages.load(ALICE);

		languages.report(ALICE, Locale.ROOT);
		assertEquals(ENGLISH, languages.effective(ALICE));
		assertEquals(new Report(ALICE, Locale.ROOT), store.getReports().take());

		languages.unload(ALICE);
		languages.load(ALICE);
		assertEquals(ENGLISH, languages.effective(ALICE));

		languages.choose(ALICE, GERMAN);
		assertEquals(GERMAN, languages.effective(ALICE));
	}

	// Reported languages are stored in the order they came in, so one of Alice's would be stored before Bob's.
	@Test
	void aReportedLanguageIsStoredOnlyWhenItIsAnotherOne() throws Exception {
		languages.load(ALICE);
		languages.load(BOB);
		languages.report(ALICE, FRENCH);
		assertEquals(new Report(ALICE, FRENCH), store.getReports().take());

		languages.report(ALICE, FRENCH);
		languages.unload(ALICE);
		languages.load(ALICE);
		languages.report(ALICE, FRENCH);
		languages.report(BOB, FRENCH);
		assertEquals(new Report(BOB, FRENCH), store.getReports().take());

		languages.report(ALICE, GERMAN);
		assertEquals(new Report(ALICE, GERMAN), store.getReports().take());
	}

	@Test
	void aLanguageReportedDuringTheReadIsKept() {
		store.saveReported(ALICE, FRENCH);
		store.duringNextRead(() -> languages.report(ALICE, GERMAN));

		languages.load(ALICE);

		assertEquals(GERMAN, languages.effective(ALICE));
	}

	@Test
	void theLanguageOfAPlayerWhoIsElsewhereIsIgnored() throws Exception {
		languages.load(BOB);

		languages.report(ALICE, GERMAN);
		languages.report(BOB, GERMAN);

		assertEquals(ENGLISH, languages.effective(ALICE));
		assertEquals(new Report(BOB, GERMAN), store.getReports().take());
	}

	@Test
	void aPlayerIsForgottenWithTheirConnection() {
		store.saveChoice(ALICE, GERMAN);
		store.saveReported(ALICE, FRENCH);
		languages.load(ALICE);

		languages.unload(ALICE);

		assertNothingChosen();
		assertEquals(ENGLISH, languages.effective(ALICE));
	}

	@Test
	void aPlayerWhoJoinsAgainKeepsTheirChoiceWhenTheOldConnectionEnds() {
		store.saveChoice(ALICE, GERMAN);
		languages.load(ALICE);
		languages.load(ALICE);

		languages.unload(ALICE);
		assertChosen(GERMAN);

		languages.unload(ALICE);
		assertNothingChosen();
	}

	@Test
	void aPlayerWhoJoinsAgainHasTheChoiceTheyStoredMeanwhile() {
		store.saveChoice(ALICE, ENGLISH);
		languages.load(ALICE);
		store.saveChoice(ALICE, GERMAN);

		languages.load(ALICE);

		assertChosen(GERMAN);
	}

	@Test
	void aChoiceFromAnotherInstanceIsKeptWhenItArrivesDuringTheRead() {
		store.saveChoice(ALICE, ENGLISH);
		store.duringNextRead(() -> replication.receive(new LanguageChosen(ALICE, GERMAN)));

		languages.load(ALICE);

		assertChosen(GERMAN);
	}

	@Test
	void aResetFromAnotherInstanceIsKeptWhenItArrivesDuringTheRead() {
		store.saveChoice(ALICE, GERMAN);
		store.duringNextRead(() -> replication.receive(new LanguageChosen(ALICE, null)));

		languages.load(ALICE);

		assertNothingChosen();
	}

	@Test
	void aChoiceMadeDuringTheReadIsKept() {
		store.duringNextRead(() -> languages.choose(ALICE, GERMAN));

		languages.load(ALICE);

		assertChosen(GERMAN);
	}

	@Test
	void aReadThatBeganLaterIsNotReplacedByAnEarlierOne() {
		store.saveChoice(ALICE, ENGLISH);
		store.duringNextRead(() -> {
			store.saveChoice(ALICE, GERMAN);
			languages.load(ALICE);
		});

		languages.load(ALICE);

		assertChosen(GERMAN);
	}

	@Test
	void aReadThatOutlastsTheConnectionLeavesNothing() {
		store.saveChoice(ALICE, GERMAN);
		store.duringNextRead(() -> languages.unload(ALICE));

		languages.load(ALICE);

		assertNothingChosen();
	}

	@Test
	void aPlayerWhoseLanguagesCannotBeReadIsFollowedAllTheSame() {
		store.duringNextRead(() -> {
			throw new IllegalStateException("The database is down");
		});

		assertThrows(IllegalStateException.class, () -> languages.load(ALICE));
		assertNothingChosen();

		languages.report(ALICE, FRENCH);
		assertEquals(FRENCH, languages.effective(ALICE));

		replication.receive(new LanguageChosen(ALICE, GERMAN));
		assertChosen(GERMAN);
		assertEquals(Map.of(ALICE, GERMAN), applied);
	}

	@Test
	void aChoiceOfAPlayerWhoIsElsewhereIsIgnored() {
		replication.receive(new LanguageChosen(ALICE, GERMAN));

		assertNothingChosen();
		assertEquals(Map.of(), applied);
	}

	@Test
	void aChoiceMadeForAPlayerWhoIsElsewhereIsPassedOnButNotKept() {
		languages.choose(ALICE, GERMAN);

		assertNothingChosen();
		assertEquals(new StoredLanguages(GERMAN, null), store.find(ALICE));
		assertEquals(List.of(new LanguageChosen(ALICE, GERMAN)), replication.getPublished());
	}

	@Test
	void aChoiceIsStoredAppliedAndReplicated() {
		languages.load(ALICE);

		languages.choose(ALICE, GERMAN);

		assertChosen(GERMAN);
		assertEquals(new StoredLanguages(GERMAN, null), store.find(ALICE));
		assertEquals(Map.of(ALICE, GERMAN), applied);
		assertEquals(List.of(new LanguageChosen(ALICE, GERMAN)), replication.getPublished());
	}

	@Test
	void aLanguageThatIsNotOfferedCannotBeChosen() {
		assertThrows(IllegalArgumentException.class, () -> languages.choose(ALICE, FRENCH));

		assertNothingChosen();
		assertEquals(StoredLanguages.NONE, store.find(ALICE));
	}

	private void assertChosen(Locale language) {
		assertEquals(Optional.of(language), languages.chosen(ALICE));
	}

	private void assertNothingChosen() {
		assertEquals(Optional.empty(), languages.chosen(ALICE));
	}
}
