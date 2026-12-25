// Spawns the potion particles of tipped arrows. A wolf with a visible quiver that holds tipped arrows gives off the
// particles of the potion color, like a tipped arrow in flight does. Only a client with the mod runs this.
package dev.satyrn.wolfarmor.client.multiplayer;

import dev.satyrn.wolfarmor.world.entity.QuiverParts;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.DisplayItems;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.Gear;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.phys.Vec3;

public final class QuiverParticles {
	/** The chance per tick of a particle for each wolf. */
	private static final float CHANCE = 0.25F;

	private QuiverParticles() {
	}

	/** Runs each tick of the client level. */
	public static void tick(ClientLevel level) {
		for (Entity entity : level.entitiesForRendering()) {
			if (!(entity instanceof Wolf wolf) || wolf.isBaby() || wolf.isRemoved() || wolf.isInvisible()) {
				continue;
			}
			DisplayItems display = ClientWolfDisplay.get(wolf.getId());
			// The quiver is visible with 1 or more arrows. The same state draws the arrows in the layer.
			if (display.quiver() <= 0 || !display.ammo().is(Items.TIPPED_ARROW) || wolf.getRandom().nextFloat() > CHANCE) {
				continue;
			}
			PotionContents contents = display.ammo().get(DataComponents.POTION_CONTENTS);
			int color = contents == null ? 0xFFFFFF : contents.getColorOr(0xFFFFFF);
			Vec3 at = QuiverParts.particleAt(wolf.position(), wolf.yBodyRot, wolf.isInSittingPose(),
				ClientMangudaiStore.get(wolf.getId()) != null || Gear.shieldSlot(wolf) != null,
				wolf.getRandom());
			level.addParticle(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, ARGB.opaque(color)), at.x, at.y, at.z,
				0.0D, 0.0D, 0.0D);
		}
	}
}
