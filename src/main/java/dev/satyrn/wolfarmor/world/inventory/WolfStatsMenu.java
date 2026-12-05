// The stats that the server syncs to the screen of a wolf menu. Both menus of a client with the mod have them.
package dev.satyrn.wolfarmor.world.inventory;

public interface WolfStatsMenu {
	/** The food level of the wolf, 0 to 20, or -1 if the wolf has no hunger. */
	int foodLevel();

	/** The saturation of the wolf in tenths. */
	int saturationTenths();

	/** The absorption of the wolf in half hearts, rounded up. */
	int absorption();
}
