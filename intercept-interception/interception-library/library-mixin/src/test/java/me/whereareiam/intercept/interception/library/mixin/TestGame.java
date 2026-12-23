package me.whereareiam.intercept.interception.library.mixin;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.neoforged.fml.loading.LoadingModList;

import java.util.List;
import java.util.Map;

/**
 * The game's classes and what they register, such as its items, without a server and without mods.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class TestGame {
	/**
	 * Loads them, as the game does when it starts. It asks NeoForge's loader for the mods first, and hears of none.
	 */
	static void load() {
		LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}
}
