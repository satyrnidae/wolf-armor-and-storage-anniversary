// The pose of a Mangudai rider for one frame, The render state extraction copies it off the entity.
package dev.satyrn.wolfarmor.client.renderer.entity.state;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiKind;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiState;
import net.minecraft.client.renderer.item.ItemStackRenderState;

/**
 * @param kind the weapon of the rider
 * @param phase the part of the cycle
 * @param progress the part of the phase that has passed, from 0 to 1, with the partial tick
 * @param held the weapon in the hands of the rider, with the model of the pull stage
 * @param lookYaw the world yaw of the look of the rider, from its own eyes to the target, in degrees
 * @param lookPitch the pitch of that look in degrees, negative is up
 */
public record MangudaiPose(MangudaiKind kind, MangudaiState.Phase phase, float progress, ItemStackRenderState held,
	float lookYaw, float lookPitch) {
}
