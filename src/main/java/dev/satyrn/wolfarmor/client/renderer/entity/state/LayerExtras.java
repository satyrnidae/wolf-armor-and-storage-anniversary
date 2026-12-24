// The data that the wolf layers need for one frame. The render mixin copies it from the entity into the render state.
package dev.satyrn.wolfarmor.client.renderer.entity.state;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.resources.Identifier;

/**
 * The wolf data that the layers need for one frame. The render state extraction copies it off the entity. A render
 * layer only sees the render state, never the entity.
 *
 * @param hasChest whether the wolf has a chest, from the chest payload of the server, see ClientChestStore
 * @param heldItem the wolf's main hand item, or the food it eats, drawn at its mouth. Empty for a shield or a totem
 * @param shield the shield of the wolf, from the off hand or the main hand, drawn on its back
 * @param totem the totem of the wolf, from the off hand or the main hand, drawn at its collar
 * @param swingPitch pitch of the hanging totem in radians, positive to the front
 * @param swingRoll roll of the hanging totem in radians, positive to the left
 * @param tool true if the item is a tool or a weapon. The mouth layer holds those by the blade, not as the fox does
 * @param spear true if the item is a spear. It uses the model of the player hand, held flat and choked up
 * @param trident true if the item is a trident. It uses the model of the player hand, held choked up
 * @param axe true if the item is an axe. It is held larger, flipped, and nearer to the middle of the haft
 * @param hung a pickaxe, a shovel or a hoe. The wolf cannot use it, so it hangs from the side of the mane
 * @param hung2 the second hung tool, on the other side of the mane than the first
 * @param leftHanded true if the wolf is left handed. Items in the mouth and the hung tool use the mirror side
 * @param slung a bow, a crossbow, a sword, a spear or a trident. It lies on the back of the wolf
 * @param slungBack the back pose of the slung item. A spear or a trident uses the long held model and lies along the
 *     spine. A crossbow has its own angle
 * @param jab the forward slide of the spear in blocks during an attack, see ItemPlacement.jab
 * @param mangudai the pose of the Mangudai rider, or null if the wolf has no rider
 * @param quiver the quiver state from the server, -1 for no quiver or the number of arrows, 0 to 3
 * @param arrowTexture the entity texture of the shafts of the arrows in the quiver, from the ammo item of the wolf
 * @param tipTexture the entity texture of the heads of the arrows
 * @param tipColor the ARGB tint of the heads. It is the potion color of a tipped arrow, else white
 * @param chestVariant the variant of the chest. The chest layer picks the texture by the variant and the weathering
 * @param chestWeathering the copper weathering stage of the chest
 */
public record LayerExtras(boolean hasChest, ItemStackRenderState heldItem, ItemStackRenderState shield,
	ItemStackRenderState totem, float swingPitch, float swingRoll,
	boolean tool, boolean spear, boolean trident, boolean axe, ItemStackRenderState hung, ItemStackRenderState hung2, boolean leftHanded,
	ItemStackRenderState slung, dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.Gear.Back slungBack, float jab,
	MangudaiPose mangudai, dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant chestVariant,
	dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.CopperWeatheringStage chestWeathering,
	int quiver, Identifier arrowTexture, Identifier tipTexture, int tipColor) {
	public static final RenderStateDataKey<LayerExtras> KEY = RenderStateDataKey.create(() -> "wolfarmor:extras");
}
