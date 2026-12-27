package me.whereareiam.intercept.common;

import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import com.google.inject.multibindings.Multibinder;
import me.whereareiam.configura.Configura;
import me.whereareiam.configura.feature.comment.CommentFeature;
import me.whereareiam.configura.type.Format;
import me.whereareiam.intercept.common.api.ApiLifecycle;
import me.whereareiam.intercept.common.api.ReadyLifecycle;
import me.whereareiam.intercept.common.config.SettingsProvider;
import me.whereareiam.intercept.common.language.DefaultLanguageService;
import me.whereareiam.intercept.common.language.ReportedLanguageWriter;
import me.whereareiam.intercept.common.message.DefaultMessageService;
import me.whereareiam.intercept.common.message.RevisionPoll;
import me.whereareiam.intercept.common.translation.DefaultTranslationService;
import me.whereareiam.intercept.config.Settings;
import me.whereareiam.intercept.language.LanguageService;
import me.whereareiam.intercept.lifecycle.RuntimeLifecycle;
import me.whereareiam.intercept.message.MessageService;
import me.whereareiam.intercept.message.TranslationService;
import me.whereareiam.semantica.catalog.Layer;

/**
 * Binds what every platform shares: settings, the catalog, shared messages and languages. Platforms add their own
 * configuration; persistence and replication add theirs.
 */
public final class CommonConfiguration extends AbstractModule {
	@Override
	protected void configure() {
		bind(Settings.class).toProvider(SettingsProvider.class);
		bind(TranslationService.class).to(DefaultTranslationService.class);
		bind(MessageService.class).to(DefaultMessageService.class);
		bind(LanguageService.class).to(DefaultLanguageService.class);

		// The default texts of the parts that declare some, each a layer of its own.
		Multibinder.newSetBinder(binder(), Layer.class);

		Multibinder<RuntimeLifecycle> lifecycles = Multibinder.newSetBinder(binder(), RuntimeLifecycle.class);
		lifecycles.addBinding().to(SettingsProvider.class);
		lifecycles.addBinding().to(DefaultTranslationService.class);
		lifecycles.addBinding().to(DefaultMessageService.class);
		lifecycles.addBinding().to(RevisionPoll.class);

		lifecycles.addBinding().to(ReportedLanguageWriter.class);
		lifecycles.addBinding().to(DefaultLanguageService.class);

		lifecycles.addBinding().to(ApiLifecycle.class);
		lifecycles.addBinding().to(ReadyLifecycle.class);
	}

	@Provides
	@Singleton
	Configura configura() {
		return Configura.builder()
				.format(Format.YAML)
				.feature(CommentFeature.defaults())
				.build();
	}
}
