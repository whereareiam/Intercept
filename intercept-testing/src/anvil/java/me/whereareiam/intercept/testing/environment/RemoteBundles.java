package me.whereareiam.intercept.testing.environment;

/**
 * Whether a test network downloads the remote bundles of {@link me.whereareiam.intercept.testing.fixture.Bundles},
 * and how their web server lays them out.
 */
public enum RemoteBundles {
	/**
	 * No remote bundles.
	 */
	NONE,
	/**
	 * The folder {@code semantica-cli bundle} writes, read with the default templates: {@code manifest.json} and
	 * {@code <product>/<language>.json}.
	 */
	STANDARD,
	/**
	 * Files kept by their content, read with templates of their own: the manifest at {@code current} and each bundle
	 * at {@code by-hash/<hash>/<language>.json}.
	 */
	BY_HASH
}
