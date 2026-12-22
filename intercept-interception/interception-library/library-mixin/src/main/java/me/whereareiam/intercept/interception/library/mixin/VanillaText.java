package me.whereareiam.intercept.interception.library.mixin;

import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.interception.library.TextForm;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import net.minecraft.core.HolderLookup;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * The game's text, converted to Adventure's and back through their shared JSON form; NeoForge on Minecraft 1.21.1 has
 * no Adventure platform that converts directly. The game sends its keys unrendered, so they are rendered here, through
 * the global translator.
 */
@RequiredArgsConstructor
public final class VanillaText implements TextForm<net.minecraft.network.chat.Component> {
	// The registries a text's contents refer to, such as the item it shows.
	private final @NotNull HolderLookup.Provider registries;

	@Override
	public @NotNull Component read(net.minecraft.network.chat.@NotNull Component text) {
		return GsonComponentSerializer.gson().deserialize(net.minecraft.network.chat.Component.Serializer.toJson(text, registries));
	}

	@Override
	public @NotNull Component render(@NotNull Component text, @NotNull Locale language) {
		return GlobalTranslator.render(text, language);
	}

	@Override
	public net.minecraft.network.chat.@NotNull Component write(@NotNull Component text) {
		net.minecraft.network.chat.Component converted = net.minecraft.network.chat.Component.Serializer.fromJson(
				GsonComponentSerializer.gson().serialize(text),
				registries
		);

		return converted == null ? net.minecraft.network.chat.Component.empty() : converted;
	}
}
