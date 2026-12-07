// The values that the stats under the name tag need. The render state extraction copies them off the wolf. A frame
// draws from this record only.
package dev.satyrn.wolfarmor.client.renderer.entity.state;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import org.jspecify.annotations.NullMarked;

/**
 * @param health     the health, rounded up
 * @param maxHealth  the maximum health
 * @param absorption the absorption in health points
 * @param armor      the armor value
 * @param food       the food level 0 to 20, or -1 if the wolf shows no food
 * @param saturation the saturation in tenths
 * @param effects    the effect flags of WolfStatus
 * @param age        the age of the wolf in ticks with the partial tick
 * @param nameShown  true if the wolf shows a name tag, so the stats go below it
 */
@NullMarked
public record WolfStatusView(int health, float maxHealth, int absorption, int armor, int food, int saturation,
	int effects, float age, boolean nameShown) {
	public static final RenderStateDataKey<WolfStatusView> KEY = RenderStateDataKey.create(() -> "wolfarmor:status");
}
