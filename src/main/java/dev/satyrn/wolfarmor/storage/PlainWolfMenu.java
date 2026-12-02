// The plain menu of a wolf for a client without the mod. A plain slot takes any item, so every slot is replaced by a slot
// with the rule of its place. A click on the chest slot of a wolf with a chest removes the chest. A chest item put in the
// chest slot of a wolf without a chest attaches it, and the menu opens again with the chest slots.
package dev.satyrn.wolfarmor.storage;

import dev.satyrn.wolfarmor.menu.WolfMenu;
import java.util.function.Predicate;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class PlainWolfMenu extends ChestMenu {
	private final Wolf wolf;
	private final Player viewer;

	public PlainWolfMenu(int containerId, Inventory inventory, Wolf wolf) {
		this(containerId, inventory, wolf, WolfStorage.of(wolf).chest ? 2 : 1);
	}

	private PlainWolfMenu(int containerId, Inventory inventory, Wolf wolf, int rows) {
		this(containerId, inventory, wolf, new PlainWolfView(wolf, rows), rows);
	}

	private PlainWolfMenu(int containerId, Inventory inventory, Wolf wolf, PlainWolfView view, int rows) {
		super(rows == 2 ? MenuType.GENERIC_9x2 : MenuType.GENERIC_9x1, containerId, inventory, view, rows);
		this.wolf = wolf;
		this.viewer = inventory.player;
		for (int i = 0; i < rows * 9; i++) {
			Slot old = this.slots.get(i);
			this.slots.set(i, this.makeSlot(view, i, old.x, old.y));
		}
	}

	/** A slot that holds one item and takes only the items that pass the test. */
	private static Slot single(PlainWolfView view, int i, int x, int y, Predicate<ItemStack> accepts) {
		return new Slot(view, i, x, y) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return accepts.test(stack);
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		};
	}

	private Slot makeSlot(PlainWolfView view, int i, int x, int y) {
		Wolf wolf = this.wolf;
		if (i == WolfMenu.GEAR_ARMOR) {
			return single(view, i, x, y, stack -> stack.is(WolfActions.WOLF_ARMOR));
		}
		if (i == WolfMenu.GEAR_WEAPON) {
			return single(view, i, x, y, WolfMenu::fitsMainHand);
		}
		if (i == WolfMenu.GEAR_OFFHAND) {
			return single(view, i, x, y, WolfMenu::fitsOffhand);
		}
		if (i == PlainWolfView.CHEST_INDICATOR) {
			return new Slot(view, i, x, y) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return !WolfStorage.of(wolf).chest && stack.is(WolfActions.WOLF_CHESTS);
				}

				@Override
				public boolean mayPickup(Player player) {
					return false;
				}

				@Override
				public int getMaxStackSize() {
					return 1;
				}

				@Override
				public void set(ItemStack stack) {
					// The chest item is used up and the slot stays empty. The wolf gets the chest.
					if (!stack.isEmpty() && this.mayPlace(stack)
						&& PlainWolfMenu.this.viewer instanceof ServerPlayer player) {
						WolfActions.attachChestFromMenu(player, wolf);
						var server = player.level().getServer();
						server.schedule(new TickTask(server.getTickCount() + 1, () -> WolfChest.open(player, wolf)));
					}
				}
			};
		}
		boolean chest = view.chestSlot(i) >= 0;
		return new Slot(view, i, x, y) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return chest && WolfStorage.of(wolf).chest;
			}

			@Override
			public boolean mayPickup(Player player) {
				return chest && WolfStorage.of(wolf).chest;
			}
		};
	}

	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		if (slotIndex == PlainWolfView.CHEST_INDICATOR && WolfStorage.of(this.wolf).chest) {
			// A click on the chest takes it off.
			if (player instanceof ServerPlayer serverPlayer) {
				WolfActions.removeChestFromMenu(serverPlayer, this.wolf);
			}
			return;
		}
		super.clicked(slotIndex, button, input, player);
	}
}
