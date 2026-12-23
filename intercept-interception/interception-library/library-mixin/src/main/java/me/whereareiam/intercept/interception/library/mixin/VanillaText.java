package me.whereareiam.intercept.interception.library.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import me.whereareiam.intercept.interception.library.TextForm;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.ComponentSerialization;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * The game's text, converted to Adventure's and back through the JSON tree both build; NeoForge on Minecraft 1.21.1
 * has no Adventure platform that converts directly. The game sends its keys unrendered, so they are rendered here,
 * through the global translator.
 */
@EqualsAndHashCode
@RequiredArgsConstructor
public final class VanillaText implements TextForm<net.minecraft.network.chat.Component> {
	// The registries a text's contents refer to, such as the item it shows.
	private final @NotNull HolderLookup.Provider registries;

	@Override
	public @NotNull Component read(net.minecraft.network.chat.@NotNull Component text) {
		JsonElement tree = ComponentSerialization.CODEC.encodeStart(json(), text).getOrThrow(JsonParseException::new);

		return GsonComponentSerializer.gson().deserializeFromTree(tree);
	}

	@Override
	public @NotNull Component render(@NotNull Component text, @NotNull Locale language) {
		return GlobalTranslator.render(text, language);
	}

	@Override
	public net.minecraft.network.chat.@NotNull Component write(@NotNull Component text) {
		JsonElement tree = GsonComponentSerializer.gson().serializeToTree(text);

		return ComponentSerialization.CODEC.parse(json(), tree).getOrThrow(JsonParseException::new);
	}

	private DynamicOps<JsonElement> json() {
		return registries.createSerializationContext(JsonOps.INSTANCE);
	}
}
