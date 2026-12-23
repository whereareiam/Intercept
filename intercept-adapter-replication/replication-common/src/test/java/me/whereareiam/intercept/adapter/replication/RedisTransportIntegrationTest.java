package me.whereareiam.intercept.adapter.replication;

import com.redis.testcontainers.RedisContainer;
import me.whereareiam.intercept.replication.transport.Replication;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("integration")
class RedisTransportIntegrationTest {
	@Test
	@Timeout(value = 2, unit = TimeUnit.MINUTES)
	void aMessageReachesEveryInstanceOnTheChannelAndNoOtherChannel() throws Exception {
		try (RedisContainer redis = new RedisContainer("redis:7.2-alpine")) {
			redis.start();

			BlockingQueue<String> onB = new LinkedBlockingQueue<>();
			BlockingQueue<String> elsewhere = new LinkedBlockingQueue<>();
			try (RedisTransport a = transport(redis, "intercept");
				 RedisTransport b = transport(redis, "intercept");
				 RedisTransport other = transport(redis, "another-network")) {
				b.receive(onB::add);
				other.receive(elsewhere::add);
				awaitSubscription(a, onB);
				awaitSubscription(other, elsewhere);

				a.send("lobby-1 revision 3");
				a.send("end");
				other.send("end");

				assertEquals(Set.of("hello", "lobby-1 revision 3"), untilTheEnd(onB));
				assertEquals(Set.of("hello"), untilTheEnd(elsewhere));
			}
		}
	}

	@Test
	@Timeout(value = 2, unit = TimeUnit.MINUTES)
	void aMessageArrivesAfterRedisClosedEveryConnection() throws Exception {
		try (RedisContainer redis = new RedisContainer("redis:7.2-alpine")) {
			redis.start();

			BlockingQueue<String> onA = new LinkedBlockingQueue<>();
			BlockingQueue<String> onB = new LinkedBlockingQueue<>();
			try (RedisTransport a = transport(redis, "intercept");
				 RedisTransport b = transport(redis, "intercept")) {
				a.receive(onA::add);
				b.receive(onB::add);
				awaitSubscription(b, onA);
				awaitSubscription(a, onB);

				redis.execInContainer("redis-cli", "client", "kill", "skipme", "yes");
				awaitBothSubscriptions(redis);
				onB.clear();
				a.send("lobby-1 revision 3");

				assertEquals("lobby-1 revision 3", onB.take());
			}
		}
	}

	// A transport subscribes on its own thread, and what is sent before that is lost. The last hello stays for the test.
	private static void awaitSubscription(RedisTransport sender, BlockingQueue<String> received) throws InterruptedException {
		String line = null;
		while (line == null) {
			sender.send("hello");
			line = received.poll(100, TimeUnit.MILLISECONDS);
		}

		received.add(line);
	}

	private static void awaitBothSubscriptions(RedisContainer redis) throws Exception {
		String answer = "";
		while (!answer.equals("intercept\n2")) {
			answer = redis.execInContainer("redis-cli", "pubsub", "numsub", "intercept").getStdout().strip();
		}
	}

	// Redis hands a subscriber the lines in the order they were sent.
	private static Set<String> untilTheEnd(BlockingQueue<String> received) throws InterruptedException {
		Set<String> lines = new HashSet<>();
		String line = received.take();
		while (!line.equals("end")) {
			lines.add(line);
			line = received.take();
		}

		return lines;
	}

	private static RedisTransport transport(RedisContainer redis, String channel) {
		Replication replication = new Replication();
		replication.setEnabled(true);
		replication.setHost(redis.getHost());
		replication.setPort(redis.getFirstMappedPort());
		replication.setChannel(channel);

		return new RedisTransport(replication, Logger.getAnonymousLogger());
	}
}
