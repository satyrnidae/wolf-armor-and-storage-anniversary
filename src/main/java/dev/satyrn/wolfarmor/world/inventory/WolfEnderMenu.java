// Menu of a wolf with an ender chest or a copper chest, for a player with the mod. The menu type is generic_9x6, so
// the layout is the layout of a chest with 6 rows. Slots 0 to 26 are the storage, row by row. The storage is the
// ender inventory of the owner or the copper chest of the wolf. Slots 27 to 62 are the player inventory. Slot 63 is
// the body armor, 64 is the weapon and 65 is the off hand. The server and the client build the same class, so the
// slot packets of the server fit the client.
package dev.satyrn.wolfarmor.world.inventory;

import dev.satyrn.wolfarmor.tags.WolfArmorItemTags;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class WolfEnderMenu extends AbstractContainerMenu implements StatsMenu {
	public static final int ENDER_SLOTS = EnderView.SIZE;
	/** Slot index of the first player inventory slot. */
	public static final int PLAYER_START = ENDER_SLOTS;
	/** Slot index of the first gear slot, after the ender inventory and the player inventory. */
	public static final int GEAR_START = ENDER_SLOTS + 36;
	public static final int GEAR_END = GEAR_START + WolfMenu.GEAR_SLOTS;

	private static final Identifier ARMOR_ICON = Identifier.fromNamespaceAndPath("wolfarmor", "container/slot/wolf_armor");
	private static final Identifier OFFHAND_ICON = Identifier.withDefaultNamespace("container/slot/shield");

	private final Container ender;
	private final ContainerData stats;
	private Runnable effectSync;
	private int syncTicks;

	public WolfEnderMenu(MenuType<?> type, int containerId, Inventory inventory, Container ender, Container gear,
		ContainerData stats) {
		super(type, containerId);
		checkContainerSize(ender, ENDER_SLOTS);
		checkContainerSize(gear, WolfMenu.GEAR_SLOTS);
		this.ender = ender;
		this.stats = stats;
		this.addDataSlots(stats);
		ender.startOpen(inventory.player);
		for (int i = 0; i < ENDER_SLOTS; i++) {
			this.addSlot(new Slot(ender, i, 8 + i % 9 * 18, 72 + i / 9 * 18));
		}
		this.addStandardInventorySlots(inventory, 8, 140);
		this.addSlot(new Slot(gear, WolfMenu.GEAR_ARMOR, 8, 18) {
			@Override
			public Identifier getNoItemIcon() {
				return ARMOR_ICON;
			}

			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.is(WolfArmorItemTags.ARMOR);
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
		// The screen draws the cycling hint of this slot, so the slot has no fixed hint.
		this.addSlot(new Slot(gear, WolfMenu.GEAR_WEAPON, 8, 36) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return GearRules.fitsMainHand(stack);
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
		this.addSlot(new Slot(gear, WolfMenu.GEAR_OFFHAND, 8, 54) {
			@Override
			public Identifier getNoItemIcon() {
				return OFFHAND_ICON;
			}

			@Override
			public boolean mayPlace(ItemStack stack) {
				return GearRules.fitsOffhand(stack);
			}

			/** The slot takes 1 item. The overload with a stack gives the limit of ammo. */
			@Override
			public int getMaxStackSize() {
				return 1;
			}

			@Override
			public int getMaxStackSize(ItemStack stack) {
				return GearRules.offhandLimit(stack);
			}
		});
	}

	/** The food level of the wolf, 0 to 20, or -1 if the wolf has no hunger. The server syncs it to the screen. */
	@Override
	public int foodLevel() {
		return this.stats.get(0);
	}

	/** The saturation of the wolf in tenths. The server syncs it to the screen. */
	@Override
	public int saturationTenths() {
		return this.stats.get(1);
	}

	/** The absorption of the wolf in half hearts, rounded up. The server syncs it, because vanilla does not. */
	@Override
	public int absorption() {
		return this.stats.get(2);
	}

	/** The storage container. The server uses it to check that a menu belongs to a wolf. */
	public Container enderContainer() {
		return this.ender;
	}

	@Override
	public boolean stillValid(Player player) {
		return this.ender.stillValid(player);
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
		if (slotIndex < PLAYER_START || slotIndex >= GEAR_START) {
			// out of the ender inventory or a gear slot, into the player inventory
			if (!this.moveItemStackTo(stack, PLAYER_START, GEAR_START, true)) {
				return ItemStack.EMPTY;
			}
		} else if (stack.is(WolfArmorItemTags.ARMOR) && !this.slots.get(GEAR_START).hasItem()) {
			if (!this.moveItemStackTo(stack, GEAR_START, GEAR_START + 1, false)) {
				return ItemStack.EMPTY;
			}
		} else if (GearRules.fitsOffhand(stack)
			&& this.moveToGear(stack, WolfMenu.GEAR_OFFHAND, WolfMenu.GEAR_WEAPON)) {
			// a shield or a totem went to the off hand slot or the main hand slot
		} else if (GearRules.fitsMainHand(stack) && !GearRules.isFood(stack)
			&& this.moveToGear(stack, WolfMenu.GEAR_WEAPON)) {
			// a weapon went to the main hand slot. Food does not. A player puts it there by hand
		} else if (!this.moveItemStackTo(stack, 0, ENDER_SLOTS, false)) {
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
		this.ender.stopOpen(player);
	}
}
