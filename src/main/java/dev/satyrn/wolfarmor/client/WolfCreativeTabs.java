// Adds the wolf armors and the smithing hammer to the creative menu. The mod registers no items, so each stack is a
// vanilla base item with components. The stack data is read from the loot tables in the mod jar, the same data the
// give functions and the server use. The creative menu is client only, so this class runs on the client.
package dev.satyrn.wolfarmor.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.satyrn.wolfarmor.WolfArmorMod;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTabOutput;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;

public final class WolfCreativeTabs {
	private static final String LOOT_DIR = "data/wolfarmor/loot_table/item/";
	// Tier order of tiers.js. The hammer is separate, it goes to the tools tab.
	private static final List<String> ARMORS = List.of("leather", "copper", "chainmail", "iron", "golden", "diamond",
		"netherite");

	private WolfCreativeTabs() {
	}

	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> {
			List<ItemStack> armors = new ArrayList<>();
			for (String tier : ARMORS) {
				armors.add(stack(output, tier + "_wolf_armor"));
			}
			add(output, armors);
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output ->
			add(output, List.of(stack(output, "smithing_hammer"))));
	}

	private static void add(FabricCreativeModeTabOutput output, List<ItemStack> stacks) {
		for (ItemStack stack : stacks) {
			if (!stack.isEmpty()) {
				output.accept(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
			}
		}
	}

	/** Builds one stack from a loot table of the mod jar. An empty stack means the table is missing or invalid. */
	private static ItemStack stack(FabricCreativeModeTabOutput output, String name) {
		HolderLookup.Provider holders = output.getContext().holders();
		Path path = FabricLoader.getInstance().getModContainer(WolfArmorMod.MOD_ID)
			.flatMap(container -> container.findPath(LOOT_DIR + name + ".json")).orElse(null);
		if (path == null) {
			return ItemStack.EMPTY;
		}
		try (Reader reader = Files.newBufferedReader(path)) {
			JsonObject entry = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("pools").get(0)
				.getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject();
			JsonObject stack = new JsonObject();
			stack.add("id", entry.get("name"));
			stack.addProperty("count", 1);
			stack.add("components", entry.getAsJsonObject("modifier").get("components"));
			JsonElement parsed = stack;
			return ItemStack.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, holders), parsed)
				.resultOrPartial(error -> WolfArmorMod.LOGGER.warn("Creative stack {}: {}", name, error))
				.orElse(ItemStack.EMPTY);
		} catch (IOException | RuntimeException e) {
			WolfArmorMod.LOGGER.warn("Creative stack {} not read", name, e);
			return ItemStack.EMPTY;
		}
	}
}
