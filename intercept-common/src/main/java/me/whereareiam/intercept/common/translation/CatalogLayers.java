package me.whereareiam.intercept.common.translation;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.configura.Configura;
import me.whereareiam.intercept.common.Folders;
import me.whereareiam.intercept.message.model.SharedSnapshot;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.source.Source;
import me.whereareiam.semantica.source.file.FileSource;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * What the catalog is made of, lowest first: the texts Intercept's own parts declare, each part's as a layer it binds,
 * the remote bundles, the messages the network shares and this server's own in {@code translations/local/}.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class CatalogLayers {
	/**
	 * The owner of the layer the network shares, which each revision replaces.
	 */
	static final String SHARED = "shared";

	private static final String REMOTE = "remote";
	private static final String LOCAL = "local";
	private static final int LOCAL_PRIORITY = Layer.OVERRIDES + 100;

	private final @NotNull Set<Layer> declared;
	private final @NotNull RemoteBundles remote;
	private final @NotNull Configura configura;
	private final @NotNull Folders folders;

	/**
	 * Returns the layers the catalog starts with. The network shares nothing until its first revision is loaded.
	 *
	 * @return the layers, without the remote bundles when they are off
	 */
	public @NotNull List<Layer> atStart() {
		List<Layer> layers = new ArrayList<>(declared);
		remote.source().ifPresent(source -> layers.add(Layer.owned(REMOTE, source, Layer.SHARED)));
		layers.add(shared(SharedSnapshot.EMPTY));
		layers.add(Layer.owned(LOCAL, local(), LOCAL_PRIORITY));

		return layers;
	}

	/**
	 * Returns the layer of what the network shares, to put in the place of the one before it.
	 *
	 * @param snapshot the messages at one revision
	 * @return the layer, owned by {@link #SHARED}
	 */
	public @NotNull Layer shared(@NotNull SharedSnapshot snapshot) {
		return Layer.owned(SHARED, new SharedSource(snapshot), Layer.OVERRIDES);
	}

	private Source local() {
		return FileSource.builder(folders.local(), configura).skip(Folders.RULES).build();
	}
}
