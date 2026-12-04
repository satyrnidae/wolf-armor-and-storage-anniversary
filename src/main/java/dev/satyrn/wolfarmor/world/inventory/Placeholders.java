// The placeholder items of the plain wolf menu. A placeholder is a gray pane with the name "Placeholder". The item
// model key makes a client with the resource pack draw the texture of the slot. A client without it draws a gray pane.
// The stacks live only in the menu view. The code builds a stack at its first use, because items are not ready at class
// load.
package dev.satyrn.wolfarmor.world.inventory;

import it.unimi.dsi.fastutil.objects.ReferenceSortedSets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TooltipDisplay;

public final class Placeholders {
	private static final Map<String, ItemStack> STACKS = new ConcurrentHashMap<>();

	private Placeholders() {
	}

	/** A copy of the placeholder for a texture of {@link PlainLayout#TEXTURES}. The caller may change the copy. */
	public static ItemStack of(String texture) {
		return STACKS.computeIfAbsent(texture, Placeholders::build).copy();
	}

	private static ItemStack build(String texture) {
		ItemStack stack = new ItemStack(Items.STAINED_GLASS_PANE.pick(DyeColor.GRAY));
		stack.set(DataComponents.ITEM_NAME, Component.literal("Placeholder"));
		// The client draws no tooltip, so the player sees no hover text on a placeholder.
		stack.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, ReferenceSortedSets.emptySet()));
		stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("wolfarmor", texture + "_slot"));
		return stack;
	}
}
