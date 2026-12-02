// Screen of the wolf menu. It draws the wolf texture of the mod: the background with the armor slot and the wolf view,
// the gear slots, the 3 by 3 chest or the empty chest tiles, and the remove chest button. The art is in
// textures/gui/container/wolf.png and the sprites are in textures/gui/sprites/container.
package dev.satyrn.wolfarmor.client;

import dev.satyrn.wolfarmor.menu.WolfMenu;
import dev.satyrn.wolfarmor.net.RemoveChestPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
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

	/** Strips of stats below the menu. The first strip overlaps the last 10 rows of the background. */
	private int strips() {
		Wolf wolf = this.wolf();
		return wolf == null ? 0 : WolfStatsPanel.strips(wolf, this.menu.foodLevel());
	}

	@Override
	protected boolean hasClickedOutside(double mx, double my, int xo, int yo) {
		int height = this.strips() > 0 ? WolfStatsPanel.FIRST_ROW_Y - 1 + this.strips() * WolfStatsPanel.ROW_HEIGHT + 4
			: HEIGHT;
		return mx < xo || my < yo || mx >= xo + WIDTH || my >= yo + height;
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
				for (int col = 0; col < 3; col++) {
					this.slotFrame(graphics, left + 97 + col * 18, top + 17 + row * 18);
				}
			}
		} else {
			// An empty outline of the chest area. The 54 by 54 part of the sprite from 18, 18 is the outline.
			graphics.blit(RenderPipelines.GUI_TEXTURED, CHEST_BACKGROUND, left + 97, top + 17, 18.0F, 18.0F, 54, 54, 72, 72);
		}
		if (this.hasChest()) {
			Identifier sprite = this.buttonDown ? BUTTON_SELECTED
				: this.overButton(mouseX, mouseY) ? BUTTON_HIGHLIGHTED : BUTTON;
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, left + BUTTON_X, top + BUTTON_Y, BUTTON_SIZE,
				BUTTON_SIZE);
		}
		Wolf wolf = this.wolf();
		if (wolf != null) {
			this.statsBackground(graphics, left, top, this.strips());
			WolfStatsPanel.draw(graphics, wolf, this.menu.foodLevel(), left, top);
			InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, left + 26, top + 18, left + 80, top + 72, 30,
				0.0625F, mouseX, mouseY, wolf);
		}
	}

	/** The strips of the stats and then the bottom edge, as the legacy screen draws them. */
	private void statsBackground(GuiGraphicsExtractor graphics, int left, int top, int strips) {
		int y = top + WolfStatsPanel.FIRST_ROW_Y - 1;
		for (int i = 0; i < strips; i++) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, left, y, 0.0F, 169.0F, WIDTH, 10, 256, 256);
			y += 10;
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
