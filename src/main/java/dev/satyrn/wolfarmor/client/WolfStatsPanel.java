// The stats below the wolf screen: armor and hunger on one row, then the health bar under it. The rows sit on strips of
// the wolf texture below the menu, 10 pixels high each. Armor is on the left and hunger is on the right. The health bar
// is 20 hearts wide, and it wraps to more rows for absorption. The icons are the vanilla gui sprites.
package dev.satyrn.wolfarmor.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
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
	/** Safety limit only. Vanilla has no row limit, and the rows move closer together as their number grows. */
	private static final int MAX_ROWS = 52;
	private static final int HEARTS_PER_ROW = 20;
	private static final int ICON = 9;
	private static final int STEP = 8;
	/** Width of a heart row of 20 hearts in pixels. */
	private static final int FULL_ROW_WIDTH = (HEARTS_PER_ROW - 1) * STEP + ICON;

	private static final Identifier HEART_CONTAINER = sprite("hud/heart/container");
	private static final Identifier ARMOR_FULL = sprite("hud/armor_full");
	private static final Identifier ARMOR_HALF = sprite("hud/armor_half");
	private static final Identifier ARMOR_EMPTY = sprite("hud/armor_empty");

	private WolfStatsPanel() {
	}

	/** True if the wolf has the effect. The client does not know the effects of a wolf, so the server payload is used. */
	private static boolean has(Wolf wolf, Holder<MobEffect> effect) {
		return ClientWolfEffects.has(wolf.getId(), wolf.level().getGameTime(), effect);
	}

	private static Identifier sprite(String path) {
		return Identifier.withDefaultNamespace(path);
	}

	/** The number of heart rows. The absorption hearts follow the health hearts, as in the vanilla HUD. */
	private static int heartRows(Wolf wolf, int absorption) {
		int containers = Mth.ceil(wolf.getMaxHealth() / 2.0F) + Mth.ceil(absorption / 2.0F);
		return Mth.clamp(Mth.ceil(containers / (float) HEARTS_PER_ROW), 1, MAX_ROWS);
	}

	/**
	 * The distance between heart rows. The hearts use at most the height of 3 rows. From 4 rows on, the rows overlap
	 * to fit in that height.
	 */
	private static int rowStep(int rows) {
		return rows <= 3 ? ROW_HEIGHT : Math.max(2 * ROW_HEIGHT / (rows - 1), 2);
	}

	/** The height in pixels of the heart rows, with 1 pixel below the last row. */
	private static int heartHeight(int rows) {
		return (rows - 1) * rowStep(rows) + ROW_HEIGHT;
	}

	private static boolean hasArmor(Wolf wolf) {
		return wolf.getArmorValue() > 0;
	}

	/** True if the row of armor and hunger is shown. */
	private static boolean hasTopRow(Wolf wolf, int foodLevel) {
		return foodLevel >= 0 || hasArmor(wolf);
	}

	/** The height in pixels of all stat rows. It grows by the least number of pixels that the hearts need. */
	public static int height(Wolf wolf, int foodLevel, int absorption) {
		return heartHeight(heartRows(wolf, absorption)) + (hasTopRow(wolf, foodLevel) ? ROW_HEIGHT : 0);
	}

	/**
	 * Draws every row. The origin is the top left of the menu. The absorption is in half hearts. The client does not
	 * know the absorption of a wolf, so the menu syncs it.
	 */
	public static void draw(GuiGraphicsExtractor graphics, Wolf wolf, int foodLevel, int saturationTenths, int absorption,
		int originX, int originY) {
		int y = originY + FIRST_ROW_Y;
		// Armor and hunger span the width of a full heart row, so their outer edges line up with the hearts.
		int rowLeft = (176 - FULL_ROW_WIDTH) / 2;
		if (hasTopRow(wolf, foodLevel)) {
			if (hasArmor(wolf)) {
				drawArmor(graphics, wolf, originX + rowLeft - 1, y, false);
			}
			if (foodLevel >= 0) {
				// The hunger icons run from x + 9 to x + 90, so the last icon ends at the right end of a full heart row.
				drawHunger(graphics, wolf, foodLevel, saturationTenths, originX + rowLeft + FULL_ROW_WIDTH - 89, y);
			}
			y += ROW_HEIGHT;
		}
		// Center the bar by the width of its first row. The absorption hearts are part of the bar.
		int containers = Mth.ceil(wolf.getMaxHealth() / 2.0F) + Mth.ceil(absorption / 2.0F);
		int width = (Math.min(containers, HEARTS_PER_ROW) - 1) * STEP + ICON;
		drawHealth(graphics, wolf, absorption, originX + (176 - width) / 2, y);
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

	/**
	 * The hearts as in the vanilla HUD. The health containers come first, then the absorption containers. The first row
	 * is at the bottom, and more rows are above it. A full heart row has 20 hearts.
	 */
	private static void drawHealth(GuiGraphicsExtractor graphics, Wolf wolf, int absorption, int x, int y) {
		int health = Mth.ceil(wolf.getHealth());
		float maxHealth = wolf.getMaxHealth();
		int healthContainers = Mth.ceil(maxHealth / 2.0F);
		int total = Math.min(healthContainers + Mth.ceil(absorption / 2.0F), MAX_ROWS * HEARTS_PER_ROW);
		int rows = heartRows(wolf, absorption);
		String kind = has(wolf, MobEffects.POISON) ? "poisoned_" : has(wolf, MobEffects.WITHER) ? "withered_" : "";
		int regenIndex = has(wolf, MobEffects.REGENERATION) ? wolf.tickCount % Mth.ceil(maxHealth + 5.0F) : -1;
		for (int index = total - 1; index >= 0; index--) {
			int row = index / HEARTS_PER_ROW;
			int ix = x + index % HEARTS_PER_ROW * STEP;
			int iy = y + (rows - 1 - row) * rowStep(rows);
			if (health + absorption <= 4) {
				iy += wolf.getRandom().nextInt(2);
			}
			if (index < healthContainers && index == regenIndex) {
				iy -= 2;
			}
			icon(graphics, HEART_CONTAINER, ix, iy);
			int halves = index * 2;
			if (index >= healthContainers) {
				int absorbed = halves - healthContainers * 2;
				if (absorbed < absorption) {
					String type = kind.equals("withered_") ? "withered_" : "absorbing_";
					icon(graphics, sprite("hud/heart/" + type + (absorbed + 1 == absorption ? "half" : "full")), ix, iy);
				}
			}
			if (halves < health) {
				icon(graphics, sprite("hud/heart/" + kind + (halves + 1 == health ? "half" : "full")), ix, iy);
			}
		}
	}

	private static void drawHunger(GuiGraphicsExtractor graphics, Wolf wolf, int foodLevel, int saturationTenths,
		int x, int y) {
		String suffix = has(wolf, MobEffects.HUNGER) ? "_hunger" : "";
		int start = x + 81;
		// Vanilla bounce: with no saturation, every icon moves by -1, 0 or 1 pixel at an interval from the food level.
		boolean bounce = saturationTenths <= 0 && wolf.tickCount % (foodLevel * 3 + 1) == 0;
		for (int i = 0; i < 10; i++) {
			int ix = start - i * STEP;
			int iy = bounce ? y + wolf.getRandom().nextInt(3) - 1 : y;
			icon(graphics, sprite("hud/food_empty" + suffix), ix, iy);
			if (i * 2 + 1 < foodLevel) {
				icon(graphics, sprite("hud/food_full" + suffix), ix, iy);
			} else if (i * 2 + 1 == foodLevel) {
				icon(graphics, sprite("hud/food_half" + suffix), ix, iy);
			}
		}
	}

	private static void icon(GuiGraphicsExtractor graphics, Identifier id, int x, int y) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, ICON, ICON);
	}
}
