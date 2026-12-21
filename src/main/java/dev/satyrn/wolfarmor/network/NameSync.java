// Sends the name data of a wolf again when what it carries changes. A client without the mod then gets the new name.
// The send path rewrites the packet for that client. A client with the mod gets the real name.
package dev.satyrn.wolfarmor.network;

import java.util.Objects;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class NameSync {
	/**
	 * The least number of ticks between two sends of this class that only the hearts cause. Any other data packet of
	 * the wolf also carries the current name, see NameRewrite.
	 */
	private static final long HEALTH_TICKS = 5L;

	private NameSync() {
	}

	/** True if the hearts changed and a send is due. A change to or from null is due at once, others wait. */
	static boolean healthDue(String sent, String now, long ticksSinceSend) {
		return !Objects.equals(sent, now) && (now == null || sent == null || ticksSinceSend >= HEALTH_TICKS);
	}

	/** Runs once per tick for each wolf on a server. The first run sends data only if the wolf shows something. */
	public static void tick(Wolf wolf, ServerLevel level) {
		WolfData data = WolfHooks.of(wolf);
		Identifier weapon = NameRewrite.weaponId(wolf);
		Identifier offhand = NameRewrite.offhandId(wolf);
		Integer hunger = NameRewrite.hungerValue(wolf);
		String health = NameRewrite.heartKey(wolf);
		boolean first = !data.sentKnown;
		// The hearts change often, so a change of the hearts alone makes this class send at most once in HEALTH_TICKS.
		boolean healthDue = healthDue(data.sentHealth, health, level.getGameTime() - data.sentHealthTick);
		if (!first && !healthDue && data.sentChest == data.hasChest() && Objects.equals(data.sentWeapon, weapon)
			&& Objects.equals(data.sentOffhand, offhand)
			&& Objects.equals(data.sentHunger, hunger)) {
			return;
		}
		boolean chestChanged = !first && data.sentChest != data.hasChest();
		data.sentKnown = true;
		data.sentChest = data.hasChest();
		data.sentWeapon = weapon;
		data.sentOffhand = offhand;
		data.sentHunger = hunger;
		data.sentHealth = health;
		data.sentHealthTick = level.getGameTime();
		if (chestChanged) {
			ChestSync.broadcast(wolf);
		}
		if (first && !data.hasChest() && weapon == null && offhand == null && hunger == null && health == null) {
			return;
		}
		level.getChunkSource().sendToTrackingPlayers(wolf, NameRewrite.nameData(wolf));
	}
}
