// The orb attraction of the mod. Each rule calls Mending.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mending;

import dev.satyrn.wolfarmor.services.OrbWolfAttraction;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class ModOrbAttraction implements OrbWolfAttraction {
	@Override
	public Wolf target(ExperienceOrb orb, Wolf current) {
		return Mending.target(orb, current);
	}

	@Override
	public void pull(ExperienceOrb orb, Wolf wolf) {
		Mending.pull(orb, wolf);
	}

	@Override
	public boolean touches(ExperienceOrb orb, Wolf wolf) {
		return Mending.touches(orb, wolf);
	}

	@Override
	public boolean collect(Wolf wolf, ExperienceOrb orb) {
		return Mending.collect(wolf, orb);
	}
}
