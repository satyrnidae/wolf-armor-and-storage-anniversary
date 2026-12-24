// Mod state of one wolf. It has the chest flag, the chest inventory, and stacks that wait to drop after a data
// migration. The weapon and the off hand item are not here. They are the real equipment of the wolf.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import dev.satyrn.wolfarmor.network.StatusPayload;
import dev.satyrn.wolfarmor.world.entity.DisplayRig;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.Personality;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiState;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.DisplayItems;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestInventory;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.hunger.Hunger;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.hunger.MouthFood;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class WolfData {
	/** The container that a wolf sees in place of a chest that it may not use. It has no slots. */
	private static final SimpleContainer NOTHING = new SimpleContainer(0);

	private final Wolf wolf;
	private ChestInventory inventory;
	private boolean chest;
	/** The item that attached the chest. Empty for a chest of an older save, which counts as a plain chest. */
	private ItemStack chestItem = ItemStack.EMPTY;
	/** Stacks that did not fit after a migration. The wolf drops them on its next tick on a server. */
	private final List<ItemStack> overflow = new ArrayList<>();
	/** What the name data of this wolf showed when it was last sent. A change sends the name data again. */
	public boolean sentChest;
	public Identifier sentWeapon;
	public Identifier sentOffhand;
	public boolean sentKnown;
	/** The drumsticks the name data showed when it was last sent. Null if the name showed no hunger. */
	public Integer sentHunger;
	/** The key of the hearts that the name showed when it was last sent, and the tick of that send. */
	public String sentHealth;
	public long sentHealthTick;
	/** The status that was last sent to the clients with the mod. Null before the first send. */
	public StatusPayload sentStatus;

	/** The display items that were last sent to the clients. Null before the first send. */
	public DisplayItems sentDisplay;

	/** The display entities for the players without the mod. Null until a player without the mod tracks the wolf. */
	public DisplayRig rig;

	/** The Mangudai rider. It is not saved. */
	public final MangudaiState mangudai = new MangudaiState();

	/** The personality of the wolf. It applies to a tamed adult wolf. It is saved. */
	public Personality personality = Personality.NORMAL;
	/** The game time until which a timid wolf counts as cornered. It is not saved. */
	public long corneredUntil;

	public final Hunger hunger = new Hunger();
	/** The position at the last hunger tick. NaN before the first tick. */
	public double hungerX = Double.NaN;
	public double hungerZ = Double.NaN;
	/** Seconds until a wild wolf howls on a full moon night. Negative if no timer runs. */
	public int howlTimer = -1;
	/** Auto eat state. It has the item that the wolf eats now, the ticks left, and the ticks before it may eat again. */
	public Item eatItem;
	public int eatTime;
	public int eatCooldown;
	/** While the wolf eats, the food is in its main hand and its own main hand item waits here. */
	public ItemStack stash = ItemStack.EMPTY;
	public boolean swapped;
	/** True while the wolf eats the food that a player put in its main hand. The food stays there until the meal ends. */
	public boolean mouthMeal;
	/** The food in the main hand while the wolf eats from the ground. It is never saved and never drops. */
	public final MouthFood<ItemStack> mouthFood = new MouthFood<>();

	public WolfData(Wolf wolf) {
		this.wolf = wolf;
		this.inventory = new ChestInventory(wolf, ChestInventory.SIZE);
	}

	/** The chest container. Code that reads the items of the wolf must use {@link #carried()}. */
	public ChestInventory inventory() {
		return this.inventory;
	}

	public boolean hasChest() {
		return this.chest;
	}

	/** The item that attached the chest. Empty if no chest is attached or the chest is from an older save. */
	public ItemStack chestItem() {
		return this.chestItem;
	}

	/** True if stacks wait to drop after a data migration. */
	public boolean hasOverflow() {
		return !this.overflow.isEmpty();
	}

	public void setChest(boolean chest) {
		this.chest = chest;
	}

	public void setChestItem(ItemStack chestItem) {
		this.chestItem = chestItem;
	}

	public void addOverflow(ItemStack stack) {
		this.overflow.add(stack);
	}

	public void clearOverflow() {
		this.overflow.clear();
	}

	/**
	 * Replaces the chest container by an empty one of this size. A stack that does not fit goes to the overflow. The
	 * container keeps its place if the size does not change.
	 */
	public void resizeInventory(int size) {
		if (this.inventory.getContainerSize() == size) {
			return;
		}
		ChestInventory old = this.inventory;
		this.inventory = new ChestInventory(this.wolf, size);
		for (int slot = 0; slot < old.getContainerSize(); slot++) {
			ItemStack stack = old.getItem(slot);
			if (slot < size) {
				this.inventory.getItems().set(slot, stack);
			} else if (!stack.isEmpty()) {
				this.overflow.add(stack);
			}
		}
	}

	/**
	 * The container that the wolf may use for itself. Only a plain chest is one. A copper chest and an ender chest are
	 * storage for the owner and for golems, so the wolf sees an empty container. Code that reads the items of the wolf
	 * outside the menus, the drops and the save code must use this method and not {@link #inventory}.
	 */
	public SimpleContainer carried() {
		return carried(ChestVariant.of(this), this.inventory);
	}

	/** The container that a wolf with a chest of this variant may use. */
	static SimpleContainer carried(ChestVariant chestVariant, SimpleContainer inventory) {
		return chestVariant == ChestVariant.PLAIN ? inventory : NOTHING;
	}

	/** Attaches the chest of an item. The container gets the size of the variant of the chest. */
	public void attachChest(ItemStack item) {
		this.chest = true;
		this.chestItem = item.copyWithCount(1);
		this.resizeInventory(ChestInventory.sizeOf(ChestVariant.of(item)));
	}

	/** Removes the chest and resets the container. Returns the item that attached the chest. It may be empty. */
	public ItemStack detachChest() {
		ItemStack item = this.chestItem;
		this.chest = false;
		this.chestItem = ItemStack.EMPTY;
		this.resizeInventory(ChestInventory.SIZE);
		return item;
	}

	/** Drops the overflow of a data migration at the wolf. */
	public void dropOverflow(ServerLevel level) {
		for (ItemStack stack : this.overflow) {
			this.wolf.spawnAtLocation(level, stack.copy());
		}
		this.overflow.clear();
	}

	/**
	 * Drops the chest item of a wolf that dies with an ender chest or a copper chest. The ender inventory belongs to the
	 * owner, so nothing of it drops. The items of a copper chest drop with {@link #dropAll}. The chest of a plain wolf
	 * does not drop, as before.
	 */
	public void dropChestItem(ServerLevel level) {
		if (this.chest && ChestVariant.of(this) != ChestVariant.PLAIN) {
			this.wolf.spawnAtLocation(level, this.chestItem.copy());
			this.chestItem = ItemStack.EMPTY;
			this.chest = false;
		}
	}

	/** Drops every stack of the chest inventory and the overflow at the wolf, and empties both. */
	public void dropAll(ServerLevel level) {
		for (ItemStack stack : this.inventory.getItems()) {
			if (!stack.isEmpty()) {
				this.wolf.spawnAtLocation(level, stack.copy());
			}
		}
		this.dropOverflow(level);
		this.inventory.getItems().clear();
	}
}
