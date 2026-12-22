// The look of the arrows in the quiver of a wolf. The arrows use the entity texture of the arrow item that the wolf
// holds in the off hand, or of the first ammo stack of the plain chest. The heads of a tipped arrow use its potion
// color. The shafts stay plain.
package dev.satyrn.wolfarmor.client.renderer.entity.state;

import net.minecraft.client.renderer.entity.SpectralArrowRenderer;
import net.minecraft.client.renderer.entity.TippableArrowRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

public final class QuiverArrows {
	private QuiverArrows() {
	}

	/** The entity texture of the shafts. A rocket or an empty stack gives the plain arrow texture. */
	public static Identifier shaftTexture(ItemStack ammo) {
		return ammo.is(Items.SPECTRAL_ARROW) ? SpectralArrowRenderer.SPECTRAL_ARROW_LOCATION
			: TippableArrowRenderer.NORMAL_ARROW_LOCATION;
	}

	/** The entity texture of the heads. A tipped arrow uses the tipped texture. */
	public static Identifier tipTexture(ItemStack ammo) {
		return ammo.is(Items.TIPPED_ARROW) ? TippableArrowRenderer.TIPPED_ARROW_LOCATION : shaftTexture(ammo);
	}

	/** The ARGB tint of the heads. Only a tipped arrow has a tint, which is its potion color. */
	public static int tipColor(ItemStack ammo) {
		if (ammo.is(Items.TIPPED_ARROW)) {
			PotionContents contents = ammo.get(DataComponents.POTION_CONTENTS);
			return ARGB.opaque(contents == null ? 0xFFFFFF : contents.getColorOr(0xFFFFFF));
		}
		return -1;
	}
}
