package me.whereareiam.intercept.replication.model;

import lombok.Value;

/**
 * An instance published a new revision of the shared messages and rules.
 */
@Value
public class RevisionPublished implements Replicated {
	long revision;
}
