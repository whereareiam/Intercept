package me.whereareiam.intercept.interception.common;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.interception.MessageInterceptor;
import me.whereareiam.intercept.interception.common.rule.Replacement;
import me.whereareiam.intercept.interception.common.rule.Rule;
import me.whereareiam.intercept.interception.common.rule.RuleFileReader;
import me.whereareiam.intercept.interception.config.Interception;
import me.whereareiam.intercept.interception.type.Surface;
import me.whereareiam.intercept.message.MessageService;
import me.whereareiam.intercept.model.message.RuleFile;
import me.whereareiam.intercept.translation.TranslationService;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;

/**
 * Replaces markers first; a message without markers is then tried against the rules, highest priority first, and the
 * first rule that matches translates it. Both also find a text that is an argument of a key only the player's game
 * knows, such as the reason of a ban.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class DefaultMessageInterceptor implements MessageInterceptor {
	private final @NotNull TranslationService translations;
	private final @NotNull Provider<Interception> interception;
	private final @NotNull RuleFileReader reader;
	private final @NotNull MessageService messages;
	private final Map<String, MarkerFormat> formats = new ConcurrentHashMap<>();

	private volatile CompiledRules compiled;

	@Override
	public @Nullable Component intercept(@NotNull Surface surface, @NotNull Component message, @NotNull Locale language) {
		Interception.MessageKind settings = interception.get().of(surface);
		if (!settings.isEnabled()) return null;

		MarkerFormat format = formats.computeIfAbsent(settings.getMarker(), MarkerFormat::of);
		Component marked = MessageTexts.translate(message, text -> replaceMarkers(text, format, language));
		if (marked != null || !settings.isRules()) return marked;

		return MessageTexts.translate(message, text -> applyRules(text, surface, language));
	}

	private @Nullable Component replaceMarkers(Component text, MarkerFormat format, Locale language) {
		if (!format.getPattern().matcher(plain(text)).find()) return null;

		return text.replaceText(TextReplacementConfig.builder()
				.match(format.getPattern())
				.replacement((marker, builder) -> {
					Message message = format.read(marker);
					return message == null ? builder : translations.render(message, language);
				})
				.build());
	}

	private @Nullable Component applyRules(Component text, Surface surface, Locale language) {
		String plain = plain(text);

		for (Rule rule : rules()) {
			if (!rule.getSurfaces().contains(surface)) continue;

			Matcher match = rule.getPattern().matcher(plain);
			if (!match.find()) continue;

			if (rule.getReplacement() == Replacement.WHOLE) return translations.render(rule.message(match), language);
			return text.replaceText(TextReplacementConfig.builder()
					.match(rule.getPattern())
					.replacement((part, builder) -> translations.render(rule.message(part), language))
					.build());
		}

		return null;
	}

	private static String plain(Component text) {
		return PlainTextComponentSerializer.plainText().serialize(text);
	}

	// The service keeps one list of files until it loads them again, so another list means other rules.
	private List<Rule> rules() {
		List<RuleFile> files = messages.rules();
		CompiledRules current = compiled;
		if (current == null || current.files() != files) {
			current = new CompiledRules(files, reader.read(files));
			compiled = current;
		}

		return current.rules();
	}

	/**
	 * The rules of one load of the files. Kept together, so rules read from files that are no longer in use, by a
	 * thread that was slower than the reload, are never taken for the current ones.
	 */
	private record CompiledRules(@NotNull List<RuleFile> files, @NotNull List<Rule> rules) {
	}
}
