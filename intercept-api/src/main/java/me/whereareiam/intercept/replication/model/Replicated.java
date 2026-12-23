package me.whereareiam.intercept.replication.model;

/**
 * A message one instance sends to the others.
 */
public sealed interface Replicated permits LanguageChosen, ReloadRequested, RevisionPublished {
}
