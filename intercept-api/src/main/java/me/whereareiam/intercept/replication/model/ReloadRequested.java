package me.whereareiam.intercept.replication.model;

import lombok.Value;

/**
 * An administrator asked every instance to reload.
 */
@Value
public class ReloadRequested implements Replicated {
}
