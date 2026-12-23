package me.whereareiam.intercept.common.message;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import lombok.RequiredArgsConstructor;
import me.whereareiam.configura.Configura;
import me.whereareiam.configura.exception.ConfigException;
import me.whereareiam.intercept.common.Folders;
import me.whereareiam.intercept.message.model.SharedChanges;
import me.whereareiam.intercept.message.model.SharedSnapshot;
import me.whereareiam.semantica.source.Source;
import me.whereareiam.semantica.source.file.FileSource;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * The shared folders on disk: {@code translations/}, with a folder per language, {@code all/} for messages of every
 * language and {@code rules/}, which an administrator edits, and an untouched copy of the same revision in
 * {@code .cache/shared/}, which tells what the administrator changed.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class SharedFolders {
	private final @NotNull Configura configura;
	private final @NotNull Folders folders;
	private final @Named("intercept") @NotNull Logger logger;

	/**
	 * Reads what the administrator changed since the folders were last written.
	 *
	 * @return the changes, empty when the folders match the revision they were written from
	 * @throws IOException when a file cannot be read
	 */
	@NotNull PendingChanges pending() throws IOException {
		return PendingChanges.between(read(base()), read(working()));
	}

	/**
	 * Writes a revision to both copies, keeping the administrator's unpublished changes in {@code translations/}.
	 *
	 * @param snapshot the revision
	 * @param pending  unpublished changes to keep on top of it
	 * @throws IOException when a file cannot be written
	 */
	void write(@NotNull SharedSnapshot snapshot, @NotNull PendingChanges pending) throws IOException {
		SharedContent revision = SharedContent.of(snapshot);
		write(base(), revision);
		write(working(), pending.applyTo(revision));

		if (!pending.isEmpty())
			logger.info("Loaded shared revision " + snapshot.getRevision() + "; unpublished changes in translations/ are kept");
	}

	private Copy working() {
		return new Copy(folders.translations(), folders.rules());
	}

	private Copy base() {
		Path cache = folders.cache("shared");
		return new Copy(cache, cache.resolve(Folders.RULES));
	}

	private SharedContent read(Copy copy) throws IOException {
		Map<SharedChanges.MessageKey, SharedContent.FileText> messages = new LinkedHashMap<>();
		Source.Content content = FileSource.builder(copy.messages(), configura)
				.skip(Folders.NOT_LANGUAGES.toArray(String[]::new))
				.build()
				.load();
		for (Locale language : content.getLocales()) {
			content.entries(language).forEach((key, entry) -> messages.put(
					new SharedChanges.MessageKey(language, key),
					new SharedContent.FileText(file(entry.origin(), key), entry.text())
			));
		}

		return new SharedContent(messages, RuleFiles.texts(copy.rules()));
	}

	private void write(Copy copy, SharedContent content) throws IOException {
		clearLanguages(copy.messages());
		clear(copy.rules());

		Map<Path, ObjectNode> files = new TreeMap<>();
		content.getMessages().forEach((id, text) -> {
			Path file = copy.messages().resolve(folder(id.getLanguage())).resolve(text.getFile());
			ObjectNode node = files.computeIfAbsent(file, ignored -> configura.mapper().createObjectNode());
			node.put(relativeKey(text.getFile(), id.getKey()), text.getText());
		});
		for (Map.Entry<Path, ObjectNode> file : files.entrySet()) write(file.getKey(), file.getValue());

		for (Map.Entry<String, String> rule : content.getRules().entrySet()) {
			Path file = copy.rules().resolve(rule.getKey());
			Files.createDirectories(file.getParent());
			Files.writeString(file, rule.getValue(), StandardCharsets.UTF_8);
		}
	}

	private void write(Path file, ObjectNode messages) throws IOException {
		Files.createDirectories(file.getParent());

		try {
			configura.writeNode(file, messages);
		} catch (ConfigException exception) {
			throw new IOException("Cannot write " + file, exception);
		}
	}

	// Messages for every language, such as a plugin's key made of references to neutral keys, live in all/.
	static @NotNull String folder(@NotNull Locale language) {
		return Locale.ROOT.equals(language) ? FileSource.ROOT_FOLDER : language.toLanguageTag();
	}

	// The file's path is the prefix of its keys: "server/format.yml" holds "server.format.prefix" as "prefix".
	static @NotNull String relativeKey(@NotNull String file, @NotNull String key) {
		String prefix = stem(file).replace('/', '.') + ".";
		return key.startsWith(prefix) ? key.substring(prefix.length()) : key;
	}

	static @NotNull String file(@NotNull String origin, @NotNull String key) {
		int slash = origin.indexOf('/');
		if (slash >= 0 && slash < origin.length() - 1) return origin.substring(slash + 1);

		int dot = key.indexOf('.');

		return (dot < 0 ? key : key.substring(0, dot)) + ".yml";
	}

	private static String stem(String file) {
		int dot = file.lastIndexOf('.');
		return dot < 0 ? file : file.substring(0, dot);
	}

	// The messages folder also holds rules/ and local/, which are not languages and are left alone.
	private static void clearLanguages(Path folder) throws IOException {
		if (!Files.isDirectory(folder)) return;

		for (Path language : children(folder)) {
			String name = language.getFileName().toString();
			if (!Files.isDirectory(language) || name.startsWith(".") || Folders.NOT_LANGUAGES.contains(name)) continue;

			clear(language);
			Files.deleteIfExists(language);
		}
	}

	private static List<Path> children(Path folder) throws IOException {
		try (Stream<Path> children = Files.list(folder)) {
			return children.toList();
		}
	}

	private static void clear(Path folder) throws IOException {
		if (!Files.isDirectory(folder)) return;

		try (Stream<Path> paths = Files.walk(folder)) {
			List<Path> files = paths.sorted(Comparator.reverseOrder()).toList();
			for (Path path : files) {
				if (path.equals(folder)) continue;
				if (Files.isDirectory(path) || isTranslationFile(path)) Files.deleteIfExists(path);
			}
		} catch (DirectoryNotEmptyException ignored) {
			// A folder that still holds a file the administrator put there is kept.
		}
	}

	private static boolean isTranslationFile(Path path) {
		String name = path.getFileName().toString();
		return RuleFiles.isYaml(path) || name.endsWith(".json") || name.endsWith(".properties");
	}

	private record Copy(Path messages, Path rules) {
	}
}
