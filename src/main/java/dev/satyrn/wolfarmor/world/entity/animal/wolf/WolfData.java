// Mod state of one wolf. It has the chest flag, the chest inventory, and stacks that wait to drop after a data
// migration. The weapon and the off hand item are not here. They are the real equipment of the wolf.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import java.util.ArrayList;
import java.util.List;

import dev.satyrn.wolfarmor.network.WolfStatusPayload;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.mangudai.MangudaiState;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class WolfData {
	public final WolfInventory inventory;
	public boolean chest;
	/** The item that attached the chest. Empty for a chest of an older save, which counts as a plain chest. */
	public ItemStack chestItem = ItemStack.EMPTY;
	/** Stacks that did not fit after a migration. The wolf drops them on its next tick on a server. */
	public final List<ItemStack> overflow = new ArrayList<>();
	/** What the name data of this wolf showed when it was last sent. A change sends the name data again. */
	public boolean sentChest;
	public net.minecraft.resources.Identifier sentWeapon;
	public net.minecraft.resources.Identifier sentOffhand;
	public boolean sentKnown;
	/** The drumsticks the name data showed when it was last sent. Null if the name showed no hunger. */
	public Integer sentHunger;
	/** The key of the hearts that the name showed when it was last sent, and the tick of that send. */
	public String sentHealth;
	public long sentHealthTick;
	/** The status that was last sent to the clients with the mod. Null before the first send. */
	public WolfStatusPayload sentStatus;

	/** The display items that were last sent to the clients. Null before the first send. */
	public WolfDisplay sentDisplay;

	/** The display entities for the players without the mod. Null until a player without the mod tracks the wolf. */
	public dev.satyrn.wolfarmor.world.entity.DisplayRig rig;

	/** The Mangudai rider. It is not saved. */
	public final MangudaiState mangudai = new MangudaiState();

	/** The personality of the wolf. It applies to a tamed adult wolf. It is saved. */
	public WolfPersonality personality = WolfPersonality.NORMAL;
	/** The game time until which a timid wolf counts as cornered. It is not saved. */
	public long corneredUntil;

	public final WolfHunger hunger = new WolfHunger();
	/** The position at the last hunger tick. NaN before the first tick. */
	public double hungerX = Double.NaN;
	public double hungerZ = Double.NaN;
	/** Seconds until a wild wolf howls on a full moon night. Negative if no timer runs. */
	public int howlTimer = -1;
	/** Auto eat state. It has the item that the wolf eats now, the ticks left, and the ticks before it may eat again. */
	public net.minecraft.world.item.Item eatItem;
	public int eatTime;
	public int eatCooldown;
	/** While the wolf eats, the food is in its main hand and its own main hand item waits here. */
	public ItemStack stash = ItemStack.EMPTY;
	public boolean swapped;
	/** True while the wolf eats the food that a player put in its main hand. The food stays there until the meal ends. */
	public boolean mouthMeal;
	/** The food in the main hand while the wolf eats from the ground. It is never saved and never drops. */
	public final WolfMouthFood<ItemStack> mouthFood = new WolfMouthFood<>();

	public WolfData(Wolf wolf) {
		this.inventory = new WolfInventory(wolf);
	}
}
