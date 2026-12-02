// The stats below the wolf screen: armor and hunger on one row, then the health bar under it. The rows sit on strips of
// the wolf texture below the menu, 10 pixels high each. Armor is on the left and hunger is on the right. The health bar
// is 20 hearts wide, and it wraps to more rows for absorption. The icons are the vanilla gui sprites.
package dev.satyrn.wolfarmor.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class WolfStatsPanel {
	/** Height of one strip of rows in pixels. */
	public static final int ROW_HEIGHT = 10;
	/** The y of the first row, from the top of the menu. The first strip starts 1 row of art above it. */
	public static final int FIRST_ROW_Y = 160;
	private static final int MAX_ROWS = 4;
	private static final int HEARTS_PER_ROW = 20;
	private static final int ICON = 9;
	private static final int STEP = 8;

	private static final Identifier HEART_CONTAINER = sprite("hud/heart/container");
	private static final Identifier ARMOR_FULL = sprite("hud/armor_full");
	private static final Identifier ARMOR_HALF = sprite("hud/armor_half");
	private static final Identifier ARMOR_EMPTY = sprite("hud/armor_empty");

	private WolfStatsPanel() {
	}

	private static Identifier sprite(String path) {
		return Identifier.withDefaultNamespace(path);
	}

	/** The number of heart rows of the wolf, for its health and absorption. */
	private static int heartRows(Wolf wolf) {
		float total = wolf.getMaxHealth() + Mth.ceil(wolf.getAbsorptionAmount());
		return Mth.clamp(Mth.ceil(total / 2.0F / HEARTS_PER_ROW), 1, MAX_ROWS);
	}

	private static boolean hasArmor(Wolf wolf) {
		return wolf.getArmorValue() > 0;
	}

	/** True if the row of armor and hunger is shown. */
	private static boolean hasTopRow(Wolf wolf, int foodLevel) {
		return foodLevel >= 0 || hasArmor(wolf);
	}

	/** The number of strips, one for each row. At least 1. */
	public static int strips(Wolf wolf, int foodLevel) {
		return heartRows(wolf) + (hasTopRow(wolf, foodLevel) ? 1 : 0);
	}

	/** Draws every row. The origin is the top left of the menu. */
	public static void draw(GuiGraphicsExtractor graphics, Wolf wolf, int foodLevel, int originX, int originY) {
		int y = originY + FIRST_ROW_Y;
		if (hasTopRow(wolf, foodLevel)) {
			if (hasArmor(wolf)) {
				drawArmor(graphics, wolf, originX + 5, y, false);
			}
			if (foodLevel >= 0) {
				drawHunger(graphics, wolf, foodLevel, originX + 176 - 95, y);
			}
			y += ROW_HEIGHT;
		}
		// center the bar by the width of its first row
		int hearts = Math.min(Mth.ceil((wolf.getMaxHealth() + Mth.ceil(wolf.getAbsorptionAmount())) / 2.0F),
			HEARTS_PER_ROW);
		int width = (hearts - 1) * STEP + ICON;
		drawHealth(graphics, wolf, originX + (176 - width) / 2, y);
	}

	private static void drawArmor(GuiGraphicsExtractor graphics, Wolf wolf, int x, int y, boolean reverse) {
		int value = wolf.getArmorValue();
		int start = reverse ? x + 81 : x;
		for (int i = 0; i < 10; i++) {
			int ix = reverse ? start - i * STEP : start + i * STEP;
			Identifier id = i * 2 + 1 < value ? ARMOR_FULL : i * 2 + 1 == value ? ARMOR_HALF : ARMOR_EMPTY;
			icon(graphics, id, ix, y);
		}
	}

	private static void drawHealth(GuiGraphicsExtractor graphics, Wolf wolf, int x, int y) {
		int health = Mth.ceil(wolf.getHealth());
		float maxHealth = wolf.getMaxHealth();
		int absorption = Mth.ceil(wolf.getAbsorptionAmount());
		int hearts = Mth.ceil((maxHealth + absorption) / 2.0F);
		String kind = wolf.hasEffect(MobEffects.POISON) ? "poisoned_" : wolf.hasEffect(MobEffects.WITHER) ? "withered_" : "";
		int regenIndex = wolf.hasEffect(MobEffects.REGENERATION) ? wolf.tickCount % Mth.ceil(maxHealth + 5.0F) : -1;
		int currentAbsorption = absorption;
		for (int index = Math.min(hearts, MAX_ROWS * HEARTS_PER_ROW) - 1; index >= 0; index--) {
			int row = index / HEARTS_PER_ROW;
			int ix = x + index % HEARTS_PER_ROW * STEP;
			int iy = y + row * ROW_HEIGHT;
			if (health <= 2) {
				iy += wolf.getRandom().nextInt(2);
			}
			if (currentAbsorption <= 0 && index == regenIndex) {
				iy -= 2;
			}
			icon(graphics, HEART_CONTAINER, ix, iy);
			if (currentAbsorption > 0) {
				boolean half = currentAbsorption == absorption && absorption % 2 == 1;
				icon(graphics, sprite("hud/heart/absorbing_" + (half ? "half" : "full")), ix, iy);
				currentAbsorption -= half ? 1 : 2;
			} else if (index * 2 + 1 < health) {
				icon(graphics, sprite("hud/heart/" + kind + "full"), ix, iy);
			} else if (index * 2 + 1 == health) {
				icon(graphics, sprite("hud/heart/" + kind + "half"), ix, iy);
			}
		}
	}

	private static void drawHunger(GuiGraphicsExtractor graphics, Wolf wolf, int foodLevel, int x, int y) {
		String suffix = wolf.hasEffect(MobEffects.HUNGER) ? "_hunger" : "";
		int start = x + 81;
		for (int i = 0; i < 10; i++) {
			int ix = start - i * STEP;
			icon(graphics, sprite("hud/food_empty" + suffix), ix, y);
			if (i * 2 + 1 < foodLevel) {
				icon(graphics, sprite("hud/food_full" + suffix), ix, y);
			} else if (i * 2 + 1 == foodLevel) {
				icon(graphics, sprite("hud/food_half" + suffix), ix, y);
			}
		}
	}

	private static void icon(GuiGraphicsExtractor graphics, Identifier id, int x, int y) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, ICON, ICON);
	}
}
