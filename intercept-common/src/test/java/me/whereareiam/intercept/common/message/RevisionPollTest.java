package me.whereareiam.intercept.common.message;

import me.whereareiam.intercept.message.RecordingMessageService;
import me.whereareiam.intercept.model.config.Settings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class RevisionPollTest {
	private final Settings settings = new Settings();
	private final RecordingMessageService messages = new RecordingMessageService();
	private final RevisionPoll poll = new RevisionPoll(messages, () -> settings, Logger.getAnonymousLogger());

	@AfterEach
	void stop() {
		poll.shutdown();
	}

	@Test
	void aPollThatFailsIsFollowedByTheNext() throws Exception {
		settings.setRevisionPoll(Duration.ofMillis(10));
		messages.setFailure(new IllegalStateException("The database is down"));

		poll.initialize();

		assertNotNull(messages.getRefreshes().poll(10, TimeUnit.SECONDS));
		assertNotNull(messages.getRefreshes().poll(10, TimeUnit.SECONDS));
	}
}
