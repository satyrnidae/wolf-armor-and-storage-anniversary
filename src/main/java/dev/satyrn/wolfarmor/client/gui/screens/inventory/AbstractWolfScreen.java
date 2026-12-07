// The parts that the screens of a wolf share. That includes the wolf view, the gear slot frames, the remove chest
// button, the stats below the panel and the effects at its side. A subclass gives a ScreenLayout and draws its own
// chest area. The stats strips always come from the wolf texture, because that texture has the strips for every panel
// height.
package dev.satyrn.wolfarmor.client.gui.screens.inventory;

import dev.satyrn.wolfarmor.client.multiplayer.ClientChestStore;
import dev.satyrn.wolfarmor.client.renderer.entity.WolfPreview;
import dev.satyrn.wolfarmor.network.RemoveChestPayload;
import dev.satyrn.wolfarmor.world.inventory.WolfStatsMenu;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CyclingSlotBackground;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public abstract class AbstractWolfScreen<T extends @NonNull AbstractContainerMenu & WolfStatsMenu>
	extends AbstractContainerScreen<T> {
	/** The texture of the plain wolf screen. It also has the strips of the stats. */
	protected static final Identifier WOLF_TEXTURE =
		Identifier.fromNamespaceAndPath("wolfarmor", "textures/gui/container/wolf.png");

	private static final Identifier CHEST_BACKGROUND =
		Identifier.fromNamespaceAndPath("wolfarmor", "textures/gui/sprites/container/wolf/chest_background.png");

	/** The hints of the empty weapon slot. They change as the hints of the smithing table do. */
	// The null analysis cannot match List.of with the parameter of the hint tick, so the check is off for this field.
	@SuppressWarnings("null")
	private static final List<Identifier> WEAPON_HINTS = List.of(
		Identifier.withDefaultNamespace("container/slot/sword"),
		Identifier.withDefaultNamespace("container/slot/axe"),
		Identifier.withDefaultNamespace("container/slot/spear"));

	/** The frame of the armor slot in the texture. It is 18 by 18 and starts 1 pixel before the item of the slot. */
	private static final int SLOT_U = 7;
	private static final int SLOT_V = 17;
	private static final int BUTTON_SIZE = 16;

	protected final ScreenLayout layout;
	protected final int wolfId;
	private boolean buttonDown;
	private final CyclingSlotBackground weaponHint;

	protected AbstractWolfScreen(T menu, Inventory inventory, Component title, int wolfId, ScreenLayout layout) {
		super(menu, inventory, title, ScreenLayout.WIDTH, layout.height());
		this.wolfId = wolfId;
		this.layout = layout;
		this.inventoryLabelY = layout.inventoryLabelY();
		this.weaponHint = new CyclingSlotBackground(layout.weaponSlot());
	}

	/** The wolf of this screen, or null if it is not loaded. */
	protected final @Nullable Wolf wolf() {
		Minecraft game = this.minecraft;
		ClientLevel level = game == null ? null : game.level;
		@Nullable Entity entity = level == null ? null : level.getEntity(this.wolfId);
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
		return stats > 0 ? this.layout.statsOffset() + WolfStatsPanel.FIRST_ROW_Y - 1 + stats + 4 : this.layout.height();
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
		return mx < xo || my < yo || mx >= xo + ScreenLayout.WIDTH || my >= yo + this.totalHeight();
	}

	protected final boolean hasChest() {
		return ClientChestStore.has(this.wolfId);
	}

	private boolean overButton(double mouseX, double mouseY) {
		return this.hasChest() && mouseX >= this.leftPos + this.layout.buttonX()
			&& mouseX < this.leftPos + this.layout.buttonX() + BUTTON_SIZE
			&& mouseY >= this.topPos + this.layout.buttonY()
			&& mouseY < this.topPos + this.layout.buttonY() + BUTTON_SIZE;
	}

	/** Draws the chest area of the panel. The subclass draws the slot frames or the empty outline. */
	protected abstract void extractChestArea(GuiGraphicsExtractor graphics, int left, int top);

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		int left = this.leftPos;
		int top = this.topPos;
		graphics.blit(RenderPipelines.GUI_TEXTURED, this.layout.texture(), left, top, 0.0F, 0.0F, ScreenLayout.WIDTH,
			this.layout.height(), 256, 256);
		// the weapon and off hand slots use the frame of the armor slot
		for (int row = 1; row <= 2; row++) {
			this.slotFrame(graphics, left + SLOT_U, top + SLOT_V + row * 18);
		}
		this.extractChestArea(graphics, left, top);
		if (this.hasChest()) {
			Identifier sprite = this.buttonDown ? this.layout.buttonSelected()
				: this.overButton(mouseX, mouseY) ? this.layout.buttonHighlighted() : this.layout.button();
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, left + this.layout.buttonX(),
				top + this.layout.buttonY(), BUTTON_SIZE, BUTTON_SIZE);
		}
		this.weaponHint.extractRenderState(this.menu, graphics, partialTick, left, top);
		WolfEffectsPanel.draw(graphics, this.font, this.wolfId, left + ScreenLayout.WIDTH, top, this.width);
		Wolf wolf = this.wolf();
		if (wolf != null) {
			int statsTop = top + this.layout.statsOffset();
			this.statsBackground(graphics, left, statsTop, this.statsHeight());
			WolfStatsPanel.draw(graphics, wolf, this.menu.foodLevel(), this.menu.saturationTenths(),
				this.menu.absorption(), left, statsTop);
			WolfPreview.run(() -> InventoryScreen.extractEntityInInventoryFollowsMouse(graphics,
				left + this.layout.viewLeft(), top + this.layout.viewTop(), left + this.layout.viewRight(),
				top + this.layout.viewBottom(), 30, 0.0625F, mouseX, mouseY, wolf));
		}
	}

	/** The strips of the stats and then the bottom edge, as the legacy screen draws them. */
	private void statsBackground(GuiGraphicsExtractor graphics, int left, int top, int height) {
		int y = top + WolfStatsPanel.FIRST_ROW_Y - 1;
		// Full strips of 10 pixels, then one short strip, so the height is exact.
		for (int rest = height; rest > 0; rest -= 10) {
			int strip = Math.min(rest, 10);
			graphics.blit(RenderPipelines.GUI_TEXTURED, WOLF_TEXTURE, left, y, 0.0F, 169.0F, ScreenLayout.WIDTH, strip,
				256, 256);
			y += strip;
		}
		graphics.blit(RenderPipelines.GUI_TEXTURED, WOLF_TEXTURE, left, y, 0.0F, 165.0F, ScreenLayout.WIDTH, 4, 256, 256);
	}

	/**
	 * Draws the empty outline of the chest area, 72 by 54. The sprite has a 54 by 54 outline from 18, 18. The left part
	 * has the left border and 18 pixels of cell. The right part is the rest of the outline without its left border.
	 */
	protected final void emptyChestArea(GuiGraphicsExtractor graphics, int left, int top) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, CHEST_BACKGROUND, left + 79, top + 17, 18.0F, 18.0F, 19, 54, 72, 72);
		graphics.blit(RenderPipelines.GUI_TEXTURED, CHEST_BACKGROUND, left + 98, top + 17, 19.0F, 18.0F, 53, 54, 72, 72);
	}

	/** Draws the frame of one slot from the texture of the layout. */
	protected final void slotFrame(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, this.layout.texture(), x, y, (float) SLOT_U, (float) SLOT_V, 18, 18,
			256, 256);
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
