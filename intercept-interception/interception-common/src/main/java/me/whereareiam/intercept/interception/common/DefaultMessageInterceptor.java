package me.whereareiam.intercept.interception.common;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import me.whereareiam.configura.Configura;
import me.whereareiam.intercept.interception.MessageInterceptor;
import me.whereareiam.intercept.interception.Surface;
import me.whereareiam.intercept.interception.common.marker.Marker;
import me.whereareiam.intercept.interception.common.marker.MarkerFormat;
import me.whereareiam.intercept.interception.common.rule.Rule;
import me.whereareiam.intercept.interception.common.rule.RuleFileReader;
import me.whereareiam.intercept.interception.config.Interception;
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
import java.util.logging.Logger;
import java.util.regex.Matcher;

/**
 * Replaces markers first; a message without markers is then tried against the rules, highest priority first, and the
 * first rule that matches translates it. Both also find a text that is an argument of a key only the player's game
 * knows, such as the reason of a ban.
 */
@Singleton
public final class DefaultMessageInterceptor implements MessageInterceptor {
	private final TranslationService translations;
	private final Provider<Interception> interception;
	private final RuleFileReader reader;
	private final MessageService messages;
	private final Map<String, MarkerFormat> formats = new ConcurrentHashMap<>();

	private volatile CompiledRules compiled;

	@Inject
	public DefaultMessageInterceptor(
			@NotNull TranslationService translations,
			@NotNull Provider<Interception> interception,
			@NotNull MessageService messages,
			@NotNull Configura configura,
			@Named("intercept") @NotNull Logger logger
	) {
		this.translations = translations;
		this.interception = interception;
		this.messages = messages;
		this.reader = new RuleFileReader(configura, logger);
	}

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
		if (!format.pattern().matcher(plain(text)).find()) return null;

		return text.replaceText(TextReplacementConfig.builder()
				.match(format.pattern())
				.replacement((result, builder) -> {
					Matcher matcher = format.pattern().matcher(result.group());
					Marker marker = matcher.matches() ? Marker.parse(matcher.group(1)) : null;

					return marker == null ? builder : translations.render(message(marker.key(), marker.arguments()), language);
				})
				.build());
	}

	private @Nullable Component applyRules(Component text, Surface surface, Locale language) {
		String plain = plain(text);

		for (Rule rule : rules()) {
			if (!rule.surfaces().contains(surface)) continue;

			Matcher matcher = rule.pattern().matcher(plain);
			if (!matcher.find()) continue;

			if (rule.whole()) return translations.render(message(rule.key(), rule.arguments(matcher)), language);
			return text.replaceText(TextReplacementConfig.builder()
					.match(rule.pattern())
					.replacement((result, builder) -> translations.render(message(rule.key(), arguments(rule, result.group())), language))
					.build());
		}

		return null;
	}

	private static String plain(Component text) {
		return PlainTextComponentSerializer.plainText().serialize(text);
	}

	private static Message message(String key, Map<String, String> arguments) {
		Message message = Message.of(key);
		for (Map.Entry<String, String> argument : arguments.entrySet()) message = message.with(argument.getKey(), argument.getValue());

		return message;
	}

	private static Map<String, String> arguments(Rule rule, String matched) {
		Matcher matcher = rule.pattern().matcher(matched);
		return matcher.find() ? rule.arguments(matcher) : Map.of();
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
