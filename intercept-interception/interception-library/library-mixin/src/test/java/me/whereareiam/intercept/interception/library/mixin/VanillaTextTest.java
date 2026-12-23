package me.whereareiam.intercept.interception.library.mixin;

import net.minecraft.ChatFormatting;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VanillaTextTest {
	private static VanillaText form;

	@BeforeAll
	static void loadGame() {
		TestGame.load();
		form = new VanillaText(RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
	}

	@Test
	void aTextIsTheSameOnceItWasReadAndWritten() {
		Component text = Component.translatable("chat.type.text", Component.literal("Alice").withStyle(ChatFormatting.GOLD), "Hello");

		assertEquals(text, form.write(form.read(text)));
	}

	@Test
	void aTextKeepsWhatHappensOnAClick() {
		ClickEvent whisper = new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/tell Alice ");
		Component text = Component.literal("Alice").withStyle(style -> style.withClickEvent(whisper));

		assertEquals(text, form.write(form.read(text)));
	}

	@Test
	void aTextKeepsTheItemItShows() {
		HoverEvent sword = new HoverEvent(HoverEvent.Action.SHOW_ITEM, new HoverEvent.ItemStackInfo(new ItemStack(Items.DIAMOND_SWORD)));
		Component text = Component.literal("a sword").withStyle(style -> style.withHoverEvent(sword));

		assertEquals(text, form.write(form.read(text)));
	}
}
