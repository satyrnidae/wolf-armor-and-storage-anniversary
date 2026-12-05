// An experience orb flies to a tamed wolf that needs experience, and the wolf takes it. The decisions are in WolfXp.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfXp;
import java.lang.ref.WeakReference;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {
	@Shadow
	private int count;
	@Shadow
	private Player followingPlayer;
	@Unique
	private WeakReference<Wolf> wolfarmor$wolf;

	// Runs before the player pull. A wolf that is the nearer taker replaces the player pull for this tick.
	@Inject(method = "followNearbyPlayer", at = @At("HEAD"), cancellable = true)
	private void wolfarmor$followWolf(CallbackInfo ci) {
		ExperienceOrb orb = (ExperienceOrb) (Object) this;
		if (orb.level().isClientSide()) {
			return;
		}
		Wolf wolf = WolfXp.target(orb, wolfarmor$wolf == null ? null : wolfarmor$wolf.get());
		wolfarmor$wolf = wolf == null ? null : new WeakReference<>(wolf);
		if (wolf != null) {
			followingPlayer = null;
			WolfXp.pull(orb, wolf);
			// The client orb follows the local player only, so the server sends each change of motion.
			((EntityAccessor) orb).wolfarmor$setNeedsSync(true);
			ci.cancel();
		}
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void wolfarmor$wolfTouch(CallbackInfo ci) {
		ExperienceOrb orb = (ExperienceOrb) (Object) this;
		Wolf wolf = wolfarmor$wolf == null ? null : wolfarmor$wolf.get();
		if (wolf == null || orb.level().isClientSide() || orb.isRemoved() || !WolfXp.touches(orb, wolf)) {
			return;
		}
		if (!WolfXp.collect(wolf, orb)) {
			// The wolf does not want this orb now. The orb searches again on its next search tick.
			wolfarmor$wolf = null;
			return;
		}
		if (--count <= 0) {
			orb.discard();
		}
	}
}
