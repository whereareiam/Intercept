package me.whereareiam.intercept.common.message;

import me.whereareiam.intercept.common.Folders;
import me.whereareiam.intercept.message.model.RuleFile;
import me.whereareiam.intercept.message.model.SharedRule;
import me.whereareiam.intercept.message.model.SharedSnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleFilesTest {
	private static final SharedSnapshot NETWORK = new SharedSnapshot(
			1,
			List.of(),
			List.of(new SharedRule("essentials.yml", "network", "Alice", Instant.EPOCH))
	);

	@TempDir
	Path dataPath;

	private RuleFiles files;

	@BeforeEach
	void start() {
		files = new RuleFiles(new Folders(dataPath));
	}

	@Test
	void thisServersOwnFilesFollowTheNetworks() throws Exception {
		Path own = dataPath.resolve("translations/local/rules");
		Files.createDirectories(own.resolve("shop"));
		Files.writeString(own.resolve("shop/buy.yaml"), "buy");
		Files.writeString(own.resolve("essentials.yml"), "own");
		Files.writeString(own.resolve("notes.txt"), "no rules");

		files.use(NETWORK);

		assertEquals(
				List.of(
						new RuleFile("essentials.yml", "network", false),
						new RuleFile("essentials.yml", "own", true),
						new RuleFile("shop/buy.yaml", "buy", true)
				),
				files.getInUse()
		);
	}

	@Test
	void aServerWithoutOwnRulesGetsTheirFolder() throws Exception {
		files.use(NETWORK);

		assertEquals(1, files.getInUse().size());
		assertTrue(Files.isDirectory(dataPath.resolve("translations/local/rules")));
	}
}
