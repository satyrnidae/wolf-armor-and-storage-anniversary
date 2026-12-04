// Menu of a wolf for a player with the mod. The layout follows the wolf screen texture. The chest has 12 slots in 4
// columns and 3 rows, numbered row by row from the top left. The slots work only while the wolf has a chest. The server
// and the client build the same class with the same slot order, so the slot packets of the server fit the client. Slots
// 0 to 11 are the chest and 12 to 47 are the player. Slot 48 is the body armor, 49 is the weapon and 50 is the off
// hand. A player without the mod gets the plain chest menu, which has no gear slots.
package dev.satyrn.wolfarmor.world.inventory;

import java.util.function.BooleanSupplier;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfActions;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfGear;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfInventory;
import dev.satyrn.wolfarmor.world.item.enchantment.WolfEnchantments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class WolfMenu extends AbstractContainerMenu {
	public static final int CHEST_SLOTS = WolfInventory.SIZE;
	public static final int GEAR_ARMOR = 0;
	public static final int GEAR_WEAPON = 1;
	public static final int GEAR_OFFHAND = 2;
	public static final int GEAR_SLOTS = 3;
	/** Slot index of the first gear slot, after the chest and the player inventory. */
	public static final int GEAR_START = CHEST_SLOTS + 36;

	private static final Identifier ARMOR_ICON = Identifier.fromNamespaceAndPath("wolfarmor", "container/slot/wolf_armor");
	private static final Identifier OFFHAND_ICON = Identifier.withDefaultNamespace("container/slot/shield");

	private final Container chest;
	private final BooleanSupplier hasChest;
	private final ContainerData stats;
	private Runnable effectSync;
	private int syncTicks;

	public WolfMenu(MenuType<?> type, int containerId, Inventory inventory, Container chest, Container gear,
		BooleanSupplier hasChest, ContainerData stats) {
		super(type, containerId);
		checkContainerSize(chest, CHEST_SLOTS);
		checkContainerSize(gear, GEAR_SLOTS);
		this.chest = chest;
		this.hasChest = hasChest;
		this.stats = stats;
		this.addDataSlots(stats);
		chest.startOpen(inventory.player);
		for (int i = 0; i < CHEST_SLOTS; i++) {
			// 4 columns and 3 rows, numbered from the left to the right and from the top to the bottom.
			int slotX = 80 + i % 4 * 18;
			int slotY = 18 + i / 4 * 18;
			this.addSlot(new Slot(chest, i, slotX, slotY) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return hasChest.getAsBoolean();
				}

				@Override
				public boolean mayPickup(Player player) {
					return hasChest.getAsBoolean();
				}

				@Override
				public boolean isActive() {
					return hasChest.getAsBoolean();
				}
			});
		}
		this.addStandardInventorySlots(inventory, 8, 84);
		this.addSlot(new Slot(gear, GEAR_ARMOR, 8, 18) {
			@Override
			public Identifier getNoItemIcon() {
				return ARMOR_ICON;
			}

			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.is(WolfActions.WOLF_ARMOR);
			}

			/** Curse of Binding. Click, shift click and swap all call this, so a cursed stack stays. */
			@Override
			public boolean mayPickup(Player player) {
				return WolfEnchantments.canRemove(this.getItem(), player);
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
		// The screen draws the cycling hint of this slot, so the slot has no fixed hint.
		this.addSlot(new Slot(gear, GEAR_WEAPON, 8, 36) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return fitsMainHand(stack);
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
		this.addSlot(new Slot(gear, GEAR_OFFHAND, 8, 54) {
			@Override
			public Identifier getNoItemIcon() {
				return OFFHAND_ICON;
			}

			@Override
			public boolean mayPlace(ItemStack stack) {
				return fitsOffhand(stack);
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
	}

	/**
	 * True if the stack is wolf food, a weapon or an axe, found by tag and component. The main hand takes only these.
	 * A bow and a crossbow never fit. They live in the chest, where the rider of Mangudai uses them.
	 */
	public static boolean fitsMainHand(ItemStack stack) {
		return !WolfGear.isLauncher(stack)
			&& (stack.is(ItemTags.WOLF_FOOD) || stack.has(DataComponents.WEAPON) || stack.is(ItemTags.AXES));
	}

	/** True if the stack is food of a wolf. A shift click does not move it to the mouth slot. */
	public static boolean isFood(ItemStack stack) {
		return stack.is(ItemTags.WOLF_FOOD) || stack.has(DataComponents.FOOD);
	}

	/** True if the stack is a totem or a shield, found by component. A modded item with the component also fits. */
	public static boolean fitsOffhand(ItemStack stack) {
		return !WolfGear.isLauncher(stack) && (WolfGear.isBackItem(stack) || stack.has(DataComponents.DEATH_PROTECTION));
	}

	/** The food level of the wolf, 0 to 20, or -1 if the wolf has no hunger. The server syncs it to the screen. */
	public int foodLevel() {
		return this.stats.get(0);
	}

	/** The saturation of the wolf in tenths. The server syncs it to the screen. */
	public int saturationTenths() {
		return this.stats.get(1);
	}

	/** The absorption of the wolf in half hearts, rounded up. The server syncs it, because vanilla does not. */
	public int absorption() {
		return this.stats.get(2);
	}

	/** The chest inventory. The server uses it to check that a menu belongs to a wolf. */
	public Container chestContainer() {
		return this.chest;
	}

	@Override
	public boolean stillValid(Player player) {
		return this.chest.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		ItemStack moved = ItemStack.EMPTY;
		Slot slot = this.slots.get(slotIndex);
		if (slot == null || !slot.hasItem()) {
			return moved;
		}
		ItemStack stack = slot.getItem();
		moved = stack.copy();
		if (slotIndex < CHEST_SLOTS || slotIndex >= GEAR_START) {
			// out of the chest or a gear slot, into the player inventory
			if (!this.moveItemStackTo(stack, CHEST_SLOTS, GEAR_START, true)) {
				return ItemStack.EMPTY;
			}
		} else if (stack.is(WolfActions.WOLF_ARMOR) && !this.slots.get(GEAR_START).hasItem()) {
			if (!this.moveItemStackTo(stack, GEAR_START, GEAR_START + 1, false)) {
				return ItemStack.EMPTY;
			}
		} else if (fitsOffhand(stack) && this.moveToGear(stack, GEAR_OFFHAND, GEAR_WEAPON)) {
			// a shield or a totem went to the off hand slot or the main hand slot
		} else if (fitsMainHand(stack) && !isFood(stack) && this.moveToGear(stack, GEAR_WEAPON)) {
			// a weapon went to the main hand slot. Food does not. A player puts it there by hand, and the wolf eats it
		} else if (!this.moveItemStackTo(stack, 0, CHEST_SLOTS, false)) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return moved;
	}

	/** Moves the stack into the first empty gear slot of the list. True if the move took the whole stack. */
	private boolean moveToGear(ItemStack stack, int... gearSlots) {
		for (int gear : gearSlots) {
			int index = GEAR_START + gear;
			if (!this.slots.get(index).hasItem() && this.moveItemStackTo(stack, index, index + 1, false)) {
				return true;
			}
		}
		return false;
	}

	/** The server sets a task that sends the effects of the wolf to the viewer. It runs once each second. */
	public void setEffectSync(Runnable sync) {
		this.effectSync = sync;
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (this.effectSync != null && this.syncTicks++ % 20 == 0) {
			this.effectSync.run();
		}
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		this.chest.stopOpen(player);
	}
}
