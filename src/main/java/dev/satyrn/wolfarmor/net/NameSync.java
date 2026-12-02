// Sends the name data of a wolf again when what it carries changes. A client without the mod then gets the new name.
// The send path rewrites the packet for that client. A client with the mod gets the real name.
package dev.satyrn.wolfarmor.net;

import java.util.Objects;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.storage.WolfData;
import dev.satyrn.wolfarmor.storage.WolfStorage;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class NameSync {
	private NameSync() {
	}

	/** Runs once per tick for each wolf on a server. The first run sends the data only if the wolf carries something. */
	public static void tick(Wolf wolf, ServerLevel level) {
		WolfData data = WolfStorage.of(wolf);
		Identifier weapon = NameRewrite.weaponId(wolf);
		Identifier offhand = NameRewrite.offhandId(wolf);
		Integer hunger = NameRewrite.hungerValue(wolf);
		boolean first = !data.sentKnown;
		if (!first && data.sentChest == data.chest && Objects.equals(data.sentWeapon, weapon)
			&& Objects.equals(data.sentOffhand, offhand)
			&& Objects.equals(data.sentHunger, hunger)) {
			return;
		}
		boolean chestChanged = !first && data.sentChest != data.chest;
		data.sentKnown = true;
		data.sentChest = data.chest;
		data.sentWeapon = weapon;
		data.sentOffhand = offhand;
		data.sentHunger = hunger;
		if (chestChanged) {
			ChestSync.broadcast(wolf);
		}
		if (first && !data.chest && weapon == null && offhand == null && hunger == null) {
			return;
		}
		if (!WolfConfig.displayEntities) {
			level.getChunkSource().sendToTrackingPlayers(wolf, NameRewrite.nameData(wolf));
		}
	}
}
