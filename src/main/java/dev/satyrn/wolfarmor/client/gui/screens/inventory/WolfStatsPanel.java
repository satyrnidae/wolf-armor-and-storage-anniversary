// The stats below the wolf screen. A heart row has 10 hearts, and a heart is 4 health points. The mod sprites for a
// quarter and three quarters of a heart are in the wolfarmor namespace. The other icons are the vanilla gui sprites.
// The layout depends on the armor and on the hunger setting:
// - No armor: the hearts, a gap, and the hunger if it is on.
// - Armor and hunger: the armor on a row above, then the hearts and the hunger.
// - Armor and no hunger: the hearts, a gap, and the armor. The armor fills from the right.
// The rows sit on strips of the wolf texture below the menu, 10 pixels high each. The hearts wrap to more rows for
// absorption.
package dev.satyrn.wolfarmor.client.gui.screens.inventory;

import dev.satyrn.wolfarmor.client.multiplayer.ClientWolfEffects;

import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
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
	private static final int HEARTS_PER_ROW = 10;
	/** The health points of one heart. A wolf with 40 health has 10 hearts. */
	private static final int POINTS_PER_HEART = 4;
	private static final int ICON = 9;
	private static final int STEP = 8;
	/** Width of a bar of 10 icons in pixels. */
	private static final int BAR_WIDTH = (HEARTS_PER_ROW - 1) * STEP + ICON;
	/** The distance between the hearts and the bar beside them. */
	private static final int GAP = 8;
	/** The bar beside the hearts moves this far to the left, so it stays inside the border of the menu. */
	private static final int SIDE_INSET = 2;
	/** The x of the hearts, when a second bar is beside them. The pair of bars is in the middle of the menu. */
	private static final int PAIR_LEFT = (176 - (2 * BAR_WIDTH + GAP)) / 2;

	private static final Identifier HEART_CONTAINER = sprite("hud/heart/container");
	private static final Identifier ARMOR_FULL = sprite("hud/armor_full");
	private static final Identifier ARMOR_HALF = sprite("hud/armor_half");
	private static final Identifier ARMOR_EMPTY = sprite("hud/armor_empty");
	/** The half armor icon for a bar that fills from the right. The sprite is in the mod. */
	private static final Identifier ARMOR_HALF_REVERSED =
		Identifier.fromNamespaceAndPath("wolfarmor", "hud/armor_half_reversed");

	private WolfStatsPanel() {
	}

	/** True if the list has the effect. The client does not know the effects of a wolf, so it uses the server payload. */
	private static boolean has(List<MobEffectInstance> effects, Holder<MobEffect> effect) {
		for (MobEffectInstance instance : effects) {
			if (instance.is(effect)) {
				return true;
			}
		}
		return false;
	}

	private static Identifier sprite(String path) {
		return Identifier.withDefaultNamespace(path);
	}

	/** The number of hearts, with the absorption hearts after the health hearts as in the vanilla HUD. */
	private static int containers(Wolf wolf, int absorption) {
		return Mth.ceil(wolf.getMaxHealth() / POINTS_PER_HEART) + Mth.ceil(absorption / (float) POINTS_PER_HEART);
	}

	/** The number of heart rows. */
	private static int heartRows(Wolf wolf, int absorption) {
		return Mth.clamp(Mth.ceil(containers(wolf, absorption) / (float) HEARTS_PER_ROW), 1, MAX_ROWS);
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

	/** True if the armor has its own row above the hearts. This is so if the hunger is on, too. */
	private static boolean hasTopRow(Wolf wolf, int foodLevel) {
		return foodLevel >= 0 && hasArmor(wolf);
	}

	/** The height in pixels of all stat rows. It grows by the least number of pixels that the hearts need. */
	public static int height(Wolf wolf, int foodLevel, int absorption) {
		return heartHeight(heartRows(wolf, absorption)) + (hasTopRow(wolf, foodLevel) ? ROW_HEIGHT : 0);
	}

	/**
	 * Draws every row. The origin is the top left of the menu. The absorption is in health points. The client does not
	 * know the absorption of a wolf, so the menu syncs it.
	 */
	public static void draw(GuiGraphicsExtractor graphics, Wolf wolf, int foodLevel, int saturationTenths, int absorption,
		int originX, int originY) {
		int y = originY + FIRST_ROW_Y;
		boolean armor = hasArmor(wolf);
		boolean hunger = foodLevel >= 0;
		List<MobEffectInstance> effects = ClientWolfEffects.get(wolf.getId(), wolf.level().getGameTime());
		if (hasTopRow(wolf, foodLevel)) {
			drawArmor(graphics, wolf, originX + PAIR_LEFT, y, false);
			y += ROW_HEIGHT;
		}
		int rows = heartRows(wolf, absorption);
		// A bar beside the hearts is on the lowest heart row.
		int sideY = y + (rows - 1) * rowStep(rows);
		int sideX = originX + PAIR_LEFT + BAR_WIDTH + GAP - SIDE_INSET;
		if (hunger || armor) {
			drawHealth(graphics, wolf, effects, absorption, originX + PAIR_LEFT, y);
			if (hunger) {
				drawHunger(graphics, wolf, effects, foodLevel, saturationTenths, sideX, sideY);
			} else {
				drawArmor(graphics, wolf, sideX, sideY, true);
			}
		} else {
			// The hearts alone are in the middle. The width is that of the first row.
			int width = (Math.min(containers(wolf, absorption), HEARTS_PER_ROW) - 1) * STEP + ICON;
			drawHealth(graphics, wolf, effects, absorption, originX + (176 - width) / 2, y);
		}
	}

	/** The armor bar. The x is its left edge. It fills from the left, or from the right if reverse is true. */
	private static void drawArmor(GuiGraphicsExtractor graphics, Wolf wolf, int x, int y, boolean reverse) {
		int value = wolf.getArmorValue();
		for (int i = 0; i < 10; i++) {
			int ix = reverse ? x + (9 - i) * STEP : x + i * STEP;
			Identifier half = reverse ? ARMOR_HALF_REVERSED : ARMOR_HALF;
			Identifier id = i * 2 + 1 < value ? ARMOR_FULL : i * 2 + 1 == value ? half : ARMOR_EMPTY;
			icon(graphics, id, ix, y);
		}
	}

	/** The sprite of a heart with 1 to 4 quarters filled. The quarter and three quarter sprites are in the mod. */
	private static Identifier heart(String kind, int quarters) {
		return switch (quarters) {
			case 1 -> Identifier.fromNamespaceAndPath("wolfarmor", "hud/heart/" + kind + "one_quarter");
			case 2 -> sprite("hud/heart/" + kind + "half");
			case 3 -> Identifier.fromNamespaceAndPath("wolfarmor", "hud/heart/" + kind + "three_quarters");
			default -> sprite("hud/heart/" + kind + "full");
		};
	}

	/**
	 * The hearts as in the vanilla HUD, with 4 health points to a heart. The health containers come first, then the
	 * absorption containers. The first row is at the bottom, and more rows are above it. A full heart row has 10 hearts.
	 */
	private static void drawHealth(GuiGraphicsExtractor graphics, Wolf wolf, List<MobEffectInstance> effects,
		int absorption, int x, int y) {
		int health = Mth.ceil(wolf.getHealth());
		float maxHealth = wolf.getMaxHealth();
		int healthContainers = Mth.ceil(maxHealth / POINTS_PER_HEART);
		int total = Math.min(containers(wolf, absorption), MAX_ROWS * HEARTS_PER_ROW);
		int rows = heartRows(wolf, absorption);
		// The seed changes once for each tick, so the shake does not change between the frames of a tick.
		Random random = new Random(wolf.tickCount * 312871L);
		String kind = has(effects, MobEffects.POISON) ? "poisoned_"
			: has(effects, MobEffects.WITHER) ? "withered_" : "";
		int regenIndex = has(effects, MobEffects.REGENERATION) ? wolf.tickCount % (healthContainers + 5) : -1;
		for (int index = total - 1; index >= 0; index--) {
			int row = index / HEARTS_PER_ROW;
			int ix = x + index % HEARTS_PER_ROW * STEP;
			int iy = y + (rows - 1 - row) * rowStep(rows);
			if (health + absorption <= POINTS_PER_HEART) {
				iy += random.nextInt(2);
			}
			if (index < healthContainers && index == regenIndex) {
				iy -= 2;
			}
			icon(graphics, HEART_CONTAINER, ix, iy);
			if (index >= healthContainers) {
				int absorbed = Mth.clamp(absorption - (index - healthContainers) * POINTS_PER_HEART, 0, POINTS_PER_HEART);
				if (absorbed > 0) {
					icon(graphics, heart(kind.equals("withered_") ? "withered_" : "absorbing_", absorbed), ix, iy);
				}
			}
			int filled = Mth.clamp(health - index * POINTS_PER_HEART, 0, POINTS_PER_HEART);
			if (filled > 0) {
				icon(graphics, heart(kind, filled), ix, iy);
			}
		}
	}

	private static void drawHunger(GuiGraphicsExtractor graphics, Wolf wolf, List<MobEffectInstance> effects,
		int foodLevel, int saturationTenths, int x, int y) {
		Random random = new Random(wolf.tickCount * 312871L);
		String suffix = has(effects, MobEffects.HUNGER) ? "_hunger" : "";
		int start = x + (HEARTS_PER_ROW - 1) * STEP;
		// Vanilla bounce. With no saturation, every icon moves by -1, 0 or 1 pixel at an interval from the food level.
		boolean bounce = saturationTenths <= 0 && wolf.tickCount % (foodLevel * 3 + 1) == 0;
		for (int i = 0; i < 10; i++) {
			int ix = start - i * STEP;
			int iy = bounce ? y + random.nextInt(3) - 1 : y;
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
