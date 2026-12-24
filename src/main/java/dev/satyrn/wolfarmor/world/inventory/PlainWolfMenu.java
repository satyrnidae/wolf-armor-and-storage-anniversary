// The plain menu of a wolf for a client without the mod. The menu is generic_9x3, or generic_9x6 for an ender or a
// copper chest wolf. PlainLayout says what each slot is. A plain slot takes any item, so each slot gets a
// replacement with the rule of its place. A placeholder slot takes and gives no item. A click on the chest slot of a
// wolf with a chest removes the chest. A chest item put in the chest slot of a wolf without a chest attaches it. The
// view then shows the chest slots at the next broadcast. An ender or a copper chest has other slots, so the menu
// reopens as the large menu after the click.
package dev.satyrn.wolfarmor.world.inventory;

import dev.satyrn.wolfarmor.tags.WolfArmorItemTags;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.PlayerActions;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import dev.satyrn.wolfarmor.world.inventory.PlainLayout.Cell;
import dev.satyrn.wolfarmor.world.item.enchantment.ArmorEnchantments;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class PlainWolfMenu extends ChestMenu {
	private final Wolf wolf;
	private final PlainWolfView view;
	private final Player viewer;
	/** True after the player attached an ender or a copper chest. The click handler then opens the large menu. */
	private boolean reopen;

	public PlainWolfMenu(int containerId, Inventory inventory, Wolf wolf) {
		this(containerId, inventory, wolf, new PlainWolfView(wolf));
	}

	private PlainWolfMenu(int containerId, Inventory inventory, Wolf wolf, PlainWolfView view) {
		this(MenuType.GENERIC_9x3, 3, containerId, inventory, wolf, view);
	}

	/**
	 * The rows are 3 for the small menu of 27 slots and 6 for the large menu of 54 slots. An ender or a copper chest
	 * wolf has the large menu. The view must have 9 slots in each row.
	 */
	protected PlainWolfMenu(MenuType<?> type, int rows, int containerId, Inventory inventory, Wolf wolf,
		PlainWolfView view) {
		super(type, containerId, inventory, view, rows);
		this.wolf = wolf;
		this.view = view;
		this.viewer = inventory.player;
		for (int i = 0; i < PlainLayout.SLOTS; i++) {
			Slot old = this.slots.get(i);
			Slot slot = this.makeSlot(i, old.x, old.y);
			// addSlot sets the menu index. The menu uses it to find the slot of a drag that ends on one slot.
			slot.index = i;
			this.slots.set(i, slot);
		}
	}

	/** A slot that holds one item and takes only the items that pass the test. */
	private Slot single(int i, int x, int y, Predicate<ItemStack> accepts) {
		return this.single(i, x, y, accepts, false);
	}

	/** As above. If binding is true, Curse of Binding keeps the stack in the slot, except for a creative player. */
	private Slot single(int i, int x, int y, Predicate<ItemStack> accepts, boolean binding) {
		return this.single(i, x, y, accepts, binding, 1, stack -> 1);
	}

	/** As above, with a stack limit that depends on the stack. */
	private Slot single(int i, int x, int y, Predicate<ItemStack> accepts, boolean binding, int max,
		ToIntFunction<ItemStack> limit) {
		return new Slot(this.view, i, x, y) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return accepts.test(stack);
			}

			@Override
			public boolean mayPickup(Player player) {
				return !binding || ArmorEnchantments.canRemove(this.getItem(), player);
			}

			@Override
			public int getMaxStackSize() {
				return max;
			}

			@Override
			public int getMaxStackSize(ItemStack stack) {
				return limit.applyAsInt(stack);
			}
		};
	}

	private Slot makeSlot(int i, int x, int y) {
		Wolf wolf = this.wolf;
		Cell cell = PlainLayout.cell(i);
		switch (cell.kind()) {
			case GEAR:
				return switch (cell.index()) {
					case WolfMenu.GEAR_ARMOR -> this.single(i, x, y, stack -> stack.is(WolfArmorItemTags.ARMOR), true);
					case WolfMenu.GEAR_WEAPON -> this.single(i, x, y, GearRules::fitsMainHand);
					default -> this.single(i, x, y, GearRules::fitsOffhand, false, 1,
						GearRules::offhandLimit);
				};
			case INDICATOR:
				return new Slot(this.view, i, x, y) {
					@Override
					public boolean mayPlace(ItemStack stack) {
						return !WolfHooks.of(wolf).hasChest() && PlayerActions.isChestItem(stack);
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
						// The slot consumes the chest item and stays empty. The wolf gets the chest.
						if (!stack.isEmpty() && this.mayPlace(stack)
							&& PlainWolfMenu.this.viewer instanceof ServerPlayer player) {
							PlayerActions.attachChestFromMenu(player, wolf, stack);
							PlainWolfMenu.this.reopen = ChestVariant.of(WolfHooks.of(wolf)).hasLargeMenu();
						}
					}
				};
			case CHEST:
				return new Slot(this.view, i, x, y) {
					@Override
					public boolean mayPlace(ItemStack stack) {
						return PlainWolfMenu.this.view.hasChestSlots();
					}

					@Override
					public boolean mayPickup(Player player) {
						return PlainWolfMenu.this.view.hasChestSlots();
					}
				};
			default:
				return new Slot(this.view, i, x, y) {
					@Override
					public boolean mayPlace(ItemStack stack) {
						return false;
					}

					@Override
					public boolean mayPickup(Player player) {
						return false;
					}
				};
		}
	}

	/** A shift click moves food of the player only to the chest slots. The main hand slot is for a player to fill. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot from = this.slots.get(slotIndex);
		if (slotIndex < this.view.getContainerSize() || !from.hasItem() || !GearRules.isFood(from.getItem())) {
			return super.quickMoveStack(player, slotIndex);
		}
		ItemStack stack = from.getItem();
		ItemStack moved = stack.copy();
		boolean any = false;
		for (int i = 0; i < this.view.getContainerSize() && !stack.isEmpty(); i++) {
			// The food goes to the chest slots, or to the storage slots of the large menu.
			PlainLayout.Kind kind = PlainLayout.cell(i).kind();
			if (kind == PlainLayout.Kind.CHEST || kind == PlainLayout.Kind.ENDER) {
				any |= this.moveItemStackTo(stack, i, i + 1, false);
			}
		}
		if (!any) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			from.setByPlayer(ItemStack.EMPTY);
		} else {
			from.setChanged();
		}
		return moved;
	}

	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		if (slotIndex >= 0 && slotIndex < PlainLayout.SLOTS) {
			if (slotIndex == PlainLayout.INDICATOR_SLOT && WolfHooks.of(this.wolf).hasChest()) {
				// A plain click with an empty cursor takes the chest off. All other clicks do nothing, so a shift click
				// or the drop key cannot drop the items of the chest.
				if (input == ContainerInput.PICKUP && this.getCarried().isEmpty()
					&& player instanceof ServerPlayer serverPlayer) {
					PlayerActions.removeChestFromMenu(serverPlayer, this.wolf);
				}
				return;
			}
			if (this.view.isPlaceholder(slotIndex)) {
				// No click on a placeholder does anything. This includes the clone action of a creative player.
				return;
			}
		}
		super.clicked(slotIndex, button, input, player);
		if (this.reopen) {
			// The click is done, so the menu may close. The new menu has the storage slots of the new chest.
			this.reopen = false;
			if (player instanceof ServerPlayer serverPlayer && WolfHooks.of(this.wolf).hasChest()) {
				ChestOpener.open(serverPlayer, this.wolf);
			}
		}
	}
}
