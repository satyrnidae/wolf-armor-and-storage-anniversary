// The rules that let a wolf take an experience orb. The orb mixin calls this interface only.
// The vanilla instance attracts no orb.
package dev.satyrn.wolfarmor.services;

import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.wolf.Wolf;

public interface OrbWolfAttraction {
	/** The attraction that never picks a wolf. */
	OrbWolfAttraction NONE = new OrbWolfAttraction() {
		@Override
		public Wolf target(ExperienceOrb orb, Wolf current) {
			return null;
		}

		@Override
		public void pull(ExperienceOrb orb, Wolf wolf) {
		}

		@Override
		public boolean touches(ExperienceOrb orb, Wolf wolf) {
			return false;
		}

		@Override
		public boolean collect(Wolf wolf, ExperienceOrb orb) {
			return false;
		}
	};

	/** The wolf that the orb flies to, or null. The current wolf is the wolf of the last tick, or null. */
	Wolf target(ExperienceOrb orb, Wolf current);

	/** Adds the pull toward the wolf to the motion of the orb. */
	void pull(ExperienceOrb orb, Wolf wolf);

	/** True if the orb touches the wolf. */
	boolean touches(ExperienceOrb orb, Wolf wolf);

	/** One pickup of one orb of a stack. Returns false and changes nothing if the wolf takes none of the orb. */
	boolean collect(Wolf wolf, ExperienceOrb orb);
}
