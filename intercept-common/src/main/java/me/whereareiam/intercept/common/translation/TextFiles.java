package me.whereareiam.intercept.common.translation;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.configura.Configura;
import me.whereareiam.intercept.common.Folders;
import me.whereareiam.semantica.source.Source;
import me.whereareiam.semantica.source.file.FileSource;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * The texts this instance reads from files: Intercept's own, which the jar brings, and the server's in
 * {@code translations/local/}.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class TextFiles {
	private static final String[] DEFAULT_FILES = {"en/intercept.yml"};

	private final @NotNull Configura configura;
	private final @NotNull Folders folders;

	/**
	 * Returns Intercept's own texts. They are copied out of the jar, so they are read like any folder.
	 *
	 * @return the source
	 * @throws UncheckedIOException if they cannot be written
	 */
	public @NotNull Source defaults() {
		Path folder = folders.cache("defaults");
		try {
			for (String file : DEFAULT_FILES) copyDefault(file, folder.resolve(file));
		} catch (IOException exception) {
			throw new UncheckedIOException("Cannot write Intercept's default messages", exception);
		}

		return FileSource.of(folder, configura);
	}

	/**
	 * Returns this server's own texts.
	 *
	 * @return the source
	 */
	public @NotNull Source local() {
		return FileSource.builder(folders.local(), configura).skip(Folders.RULES).build();
	}

	private static void copyDefault(String file, Path target) throws IOException {
		Files.createDirectories(target.getParent());

		try (InputStream input = TextFiles.class.getClassLoader().getResourceAsStream("messages/" + file)) {
			if (input == null) throw new IOException("The jar has no messages/" + file);
			Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
		}
	}
}
