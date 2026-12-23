package me.whereareiam.intercept.lifecycle;

import com.google.inject.AbstractModule;
import com.google.inject.name.Names;
import lombok.RequiredArgsConstructor;
import me.whereareiam.configura.Configura;
import me.whereareiam.configura.feature.comment.CommentFeature;
import me.whereareiam.configura.type.Format;
import me.whereareiam.intercept.library.LibraryLoader;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.logging.Logger;

/**
 * What the parts of Intercept find on every server, without one, for tests of a family's configuration: the folder, the
 * logger and the reader of its files. The libraries are on the test's class path, so none are loaded.
 */
@RequiredArgsConstructor
public final class TestHost extends AbstractModule {
	private final @NotNull Path dataPath;

	@Override
	protected void configure() {
		bind(Path.class).annotatedWith(Names.named("dataPath")).toInstance(dataPath);
		bind(Logger.class).annotatedWith(Names.named("intercept")).toInstance(Logger.getAnonymousLogger());
		bind(LibraryLoader.class).toInstance(groups -> {
		});
		bind(Configura.class).toInstance(Configura.builder()
				.format(Format.YAML)
				.feature(CommentFeature.defaults())
				.build());
	}
}
