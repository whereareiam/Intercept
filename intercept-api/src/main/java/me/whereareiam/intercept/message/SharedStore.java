package me.whereareiam.intercept.message;

import me.whereareiam.intercept.exception.StoreException;
import me.whereareiam.intercept.message.model.SharedChanges;
import me.whereareiam.intercept.message.model.SharedSnapshot;
import org.jetbrains.annotations.NotNull;

/**
 * Stores what the network shares: messages changed from the remote text and rule files, at a revision that
 * goes up with every publication.
 */
public interface SharedStore {
	/**
	 * Reads everything at the current revision.
	 *
	 * @return the snapshot
	 * @throws StoreException when it cannot be read
	 */
	@NotNull SharedSnapshot load();

	/**
	 * Reads the current revision without the content, for polling.
	 *
	 * @return the revision, {@code 0} before anything was published
	 * @throws StoreException when it cannot be read
	 */
	long revision();

	/**
	 * Applies changes in one transaction and raises the revision.
	 *
	 * @param changes the changes; empty changes leave the revision as it is
	 * @return the revision afterwards
	 * @throws StoreException when the changes cannot be stored; none of them is then
	 */
	long apply(@NotNull SharedChanges changes);
}
