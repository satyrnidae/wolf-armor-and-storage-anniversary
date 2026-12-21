// The orb attraction of the mod. Each rule calls WolfXp.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import dev.satyrn.wolfarmor.services.OrbWolfAttraction;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.ExperienceOrb;

public final class ModOrbAttraction implements OrbWolfAttraction {
	@Override
	public Wolf target(ExperienceOrb orb, Wolf current) {
		return WolfXp.target(orb, current);
	}

	@Override
	public void pull(ExperienceOrb orb, Wolf wolf) {
		WolfXp.pull(orb, wolf);
	}

	@Override
	public boolean touches(ExperienceOrb orb, Wolf wolf) {
		return WolfXp.touches(orb, wolf);
	}

	@Override
	public boolean collect(Wolf wolf, ExperienceOrb orb) {
		return WolfXp.collect(wolf, orb);
	}
}
