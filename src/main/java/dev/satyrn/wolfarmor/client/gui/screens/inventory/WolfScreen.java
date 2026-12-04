// Screen of the wolf menu. It draws the wolf texture of the mod. That includes the background, the wolf view, the gear
// slots and the remove chest button. It draws the 4 by 3 chest or the empty chest tiles. The art is in
// textures/gui/container/wolf.png and the sprites are in textures/gui/sprites/container.
package dev.satyrn.wolfarmor.client.gui.screens.inventory;

import dev.satyrn.wolfarmor.client.multiplayer.ClientChestStore;
import dev.satyrn.wolfarmor.network.RemoveChestPayload;
import dev.satyrn.wolfarmor.world.inventory.WolfMenu;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CyclingSlotBackground;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Inventory;

public class WolfScreen extends AbstractContainerScreen<WolfMenu> {
	private static final Identifier TEXTURE =
		Identifier.fromNamespaceAndPath("wolfarmor", "textures/gui/container/wolf.png");
	private static final Identifier CHEST_BACKGROUND =
		Identifier.fromNamespaceAndPath("wolfarmor", "textures/gui/sprites/container/wolf/chest_background.png");
	private static final Identifier BUTTON = Identifier.fromNamespaceAndPath("wolfarmor", "container/wolf/chest_button");
	private static final Identifier BUTTON_HIGHLIGHTED =
		Identifier.fromNamespaceAndPath("wolfarmor", "container/wolf/chest_button_highlighted");
	private static final Identifier BUTTON_SELECTED =
		Identifier.fromNamespaceAndPath("wolfarmor", "container/wolf/chest_button_selected");

	/** The hints of the empty weapon slot. They change as the hints of the smithing table do. */
	private static final List<Identifier> WEAPON_HINTS = List.of(
		Identifier.withDefaultNamespace("container/slot/sword"),
		Identifier.withDefaultNamespace("container/slot/axe"),
		Identifier.withDefaultNamespace("container/slot/spear"));

	private static final int WIDTH = 176;
	private static final int HEIGHT = 169;
	/** The frame of the armor slot in the texture. It is 18 by 18 and starts 1 pixel before the item of the slot. */
	private static final int SLOT_U = 7;
	private static final int SLOT_V = 17;
	private static final int BUTTON_X = 152;
	private static final int BUTTON_Y = 54;
	private static final int BUTTON_SIZE = 16;

	private final int wolfId;
	private boolean buttonDown;
	private final CyclingSlotBackground weaponHint =
		new CyclingSlotBackground(WolfMenu.GEAR_START + WolfMenu.GEAR_WEAPON);

	public WolfScreen(WolfMenu menu, Inventory inventory, Component title, int wolfId) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.wolfId = wolfId;
		this.inventoryLabelY = 73;
	}

	/** The wolf of this screen, or null if it is not loaded. */
	private Wolf wolf() {
		Entity entity = this.minecraft == null || this.minecraft.level == null ? null
			: this.minecraft.level.getEntity(this.wolfId);
		return entity instanceof Wolf wolf ? wolf : null;
	}

	/** Height in pixels of the stats below the menu. The first 10 rows overlap the background. 0 if no wolf is loaded. */
	private int statsHeight() {
		Wolf wolf = this.wolf();
		return wolf == null ? 0 : WolfStatsPanel.height(wolf, this.menu.foodLevel(), this.menu.absorption());
	}

	/** The height of the whole screen. It includes the menu, the stats and the bottom edge. */
	private int totalHeight() {
		int stats = this.statsHeight();
		return stats > 0 ? WolfStatsPanel.FIRST_ROW_Y - 1 + stats + 4 : HEIGHT;
	}

	@Override
	protected void init() {
		// The screen centers itself by its full height when it opens. The stats are known at this time, because the open
		// payload carries them. The screen does not move when the stats change later.
		super.init();
		this.topPos = (this.height - this.totalHeight()) / 2;
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		this.weaponHint.tick(WEAPON_HINTS);
	}

	@Override
	protected boolean hasClickedOutside(double mx, double my, int xo, int yo) {
		return mx < xo || my < yo || mx >= xo + WIDTH || my >= yo + this.totalHeight();
	}

	private boolean hasChest() {
		return ClientChestStore.has(this.wolfId);
	}

	private boolean overButton(double mouseX, double mouseY) {
		return this.hasChest() && mouseX >= this.leftPos + BUTTON_X && mouseX < this.leftPos + BUTTON_X + BUTTON_SIZE
			&& mouseY >= this.topPos + BUTTON_Y && mouseY < this.topPos + BUTTON_Y + BUTTON_SIZE;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		int left = this.leftPos;
		int top = this.topPos;
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, left, top, 0.0F, 0.0F, WIDTH, HEIGHT, 256, 256);
		// the weapon and off hand slots use the frame of the armor slot
		for (int row = 1; row <= 2; row++) {
			this.slotFrame(graphics, left + SLOT_U, top + SLOT_V + row * 18);
		}
		if (this.hasChest()) {
			for (int row = 0; row < 3; row++) {
				for (int col = 0; col < 4; col++) {
					this.slotFrame(graphics, left + 79 + col * 18, top + 17 + row * 18);
				}
			}
		} else {
			// An empty outline of the chest area, 72 by 54. The sprite has a 54 by 54 outline from 18, 18. The left part
			// has the left border and 18 pixels of cell. The right part is the rest of the outline without its left border.
			graphics.blit(RenderPipelines.GUI_TEXTURED, CHEST_BACKGROUND, left + 79, top + 17, 18.0F, 18.0F, 19, 54, 72, 72);
			graphics.blit(RenderPipelines.GUI_TEXTURED, CHEST_BACKGROUND, left + 98, top + 17, 19.0F, 18.0F, 53, 54, 72, 72);
		}
		if (this.hasChest()) {
			Identifier sprite = this.buttonDown ? BUTTON_SELECTED
				: this.overButton(mouseX, mouseY) ? BUTTON_HIGHLIGHTED : BUTTON;
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, left + BUTTON_X, top + BUTTON_Y, BUTTON_SIZE,
				BUTTON_SIZE);
		}
		this.weaponHint.extractRenderState(this.menu, graphics, partialTick, left, top);
		WolfEffectsPanel.draw(graphics, this.font, this.wolfId, left + WIDTH, top, this.width);
		Wolf wolf = this.wolf();
		if (wolf != null) {
			this.statsBackground(graphics, left, top, this.statsHeight());
			WolfStatsPanel.draw(graphics, wolf, this.menu.foodLevel(), this.menu.saturationTenths(),
				this.menu.absorption(), left, top);
			InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, left + 26, top + 18, left + 80, top + 72, 30,
				0.0625F, mouseX, mouseY, wolf);
		}
	}

	/** The strips of the stats and then the bottom edge, as the legacy screen draws them. */
	private void statsBackground(GuiGraphicsExtractor graphics, int left, int top, int height) {
		int y = top + WolfStatsPanel.FIRST_ROW_Y - 1;
		// Full strips of 10 pixels, then one short strip, so the height is exact.
		for (int rest = height; rest > 0; rest -= 10) {
			int strip = Math.min(rest, 10);
			graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, left, y, 0.0F, 169.0F, WIDTH, strip, 256, 256);
			y += strip;
		}
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, left, y, 0.0F, 165.0F, WIDTH, 4, 256, 256);
	}

	private void slotFrame(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, (float) SLOT_U, (float) SLOT_V, 18, 18, 256, 256);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.minecraft.options.keyAttack.matchesMouse(event) && this.overButton(event.x(), event.y())) {
			this.buttonDown = true;
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.buttonDown && this.minecraft.options.keyAttack.matchesMouse(event)) {
			this.buttonDown = false;
			if (this.overButton(event.x(), event.y())) {
				ClientPlayNetworking.send(new RemoveChestPayload(this.wolfId));
				this.onClose();
			}
			return true;
		}
		return super.mouseReleased(event);
	}
}
