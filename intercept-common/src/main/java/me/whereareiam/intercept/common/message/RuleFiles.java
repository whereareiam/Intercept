package me.whereareiam.intercept.common.message;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.common.Folders;
import me.whereareiam.intercept.message.model.RuleFile;
import me.whereareiam.intercept.message.model.SharedSnapshot;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * The rule files in use on this server: the network's, then the ones of its own folder
 * {@code translations/local/rules/}.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class RuleFiles {
	private final @NotNull Folders folders;

	/**
	 * The rule files in use, lowest precedence first.
	 */
	@Getter
	private volatile @NotNull List<RuleFile> inUse = List.of();

	/**
	 * Takes a revision's rule files and this server's own into use, and creates this server's folder when it has none.
	 *
	 * @param snapshot the revision
	 * @throws IOException when a file of this server cannot be read; the last files then stay in use
	 */
	void use(@NotNull SharedSnapshot snapshot) throws IOException {
		List<RuleFile> files = new ArrayList<>();
		snapshot.getRules().forEach(rule -> files.add(new RuleFile(rule.getPath(), rule.getContent(), false)));

		Files.createDirectories(folders.localRules());
		texts(folders.localRules()).forEach((path, text) -> files.add(new RuleFile(path, text, true)));
		inUse = List.copyOf(files);
	}

	/**
	 * Reads the YAML files of a folder.
	 *
	 * @param folder the folder, which may not exist
	 * @return each file's text by its path inside the folder, with forward slashes, in the order of the paths
	 * @throws IOException when a file cannot be read
	 */
	static @NotNull Map<String, String> texts(@NotNull Path folder) throws IOException {
		Map<String, String> texts = new TreeMap<>();
		if (!Files.isDirectory(folder)) return texts;

		try (Stream<Path> files = Files.walk(folder)) {
			for (Path file : files.filter(RuleFiles::isYaml).toList())
				texts.put(slashes(folder.relativize(file)), Files.readString(file, StandardCharsets.UTF_8));
		}

		return texts;
	}

	static boolean isYaml(@NotNull Path file) {
		String name = file.getFileName().toString();
		return Files.isRegularFile(file) && (name.endsWith(".yml") || name.endsWith(".yaml"));
	}

	private static String slashes(Path relative) {
		return relative.toString().replace(relative.getFileSystem().getSeparator(), "/");
	}
}
