package dev.satyrn.wolfarmor.client;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.item.ItemStackRenderState;

/**
 * Per frame wolf data the layers need, copied off the entity while the render state is extracted. A render layer only sees
 * the render state, never the entity.
 *
 * @param hasChest whether the wolf has a chest, from the chest payload of the server, see ClientChestStore
 * @param heldItem the wolf's main hand item, drawn at its mouth
 */
public record WolfExtras(boolean hasChest, ItemStackRenderState heldItem) {
	public static final RenderStateDataKey<WolfExtras> KEY = RenderStateDataKey.create(() -> "wolfarmor:extras");
}
