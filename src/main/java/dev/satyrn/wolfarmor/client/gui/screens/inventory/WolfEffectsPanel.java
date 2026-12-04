// The effects of the wolf, drawn to the right of the wolf screen. It is the layout of the vanilla inventory effects,
// but it reads the effects that the server sent for the wolf. Vanilla reads the effects of the local player.
package dev.satyrn.wolfarmor.client.gui.screens.inventory;

import dev.satyrn.wolfarmor.client.multiplayer.ClientWolfEffects;

import com.google.common.collect.Ordering;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.ComponentRenderUtils;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;

public final class WolfEffectsPanel {
	private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("container/inventory/effect_background");
	private static final Identifier BACKGROUND_AMBIENT =
		Identifier.withDefaultNamespace("container/inventory/effect_background_ambient");
	private static final int HEIGHT = 32;

	private WolfEffectsPanel() {
	}

	/** Draws the effects. The left is the right edge of the menu, the top is the top of the menu. */
	public static void draw(GuiGraphicsExtractor graphics, Font font, int wolfId, int menuRight, int top, int screenWidth) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null) {
			return;
		}
		int x = menuRight + 2;
		int available = screenWidth - x;
		List<MobEffectInstance> effects = ClientWolfEffects.get(wolfId, minecraft.level.getGameTime());
		if (effects.isEmpty() || available < HEIGHT) {
			return;
		}
		int maxWidth = available >= 120 ? available - 7 : HEIGHT;
		int step = effects.size() > 5 ? 132 / (effects.size() - 1) : 33;
		int y = top;
		float tickrate = minecraft.level.tickRateManager().tickrate();
		// Every card has the width of the widest one.
		int widest = HEIGHT;
		for (MobEffectInstance effect : effects) {
			Component duration = MobEffectUtil.formatDuration(effect, 1.0F, tickrate);
			widest = Math.max(widest, HEIGHT + Math.max(font.width(name(effect)), font.width(duration)) + 7);
		}
		int width = Math.min(maxWidth, widest);
		for (MobEffectInstance effect : Ordering.natural().sortedCopy(effects)) {
			Component name = name(effect);
			Component duration = MobEffectUtil.formatDuration(effect, 1.0F, tickrate);
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, effect.isAmbient() ? BACKGROUND_AMBIENT : BACKGROUND, x, y,
				width, HEIGHT);
			int textWidth = width - HEIGHT - 7;
			if (textWidth > 0) {
				FormattedCharSequence clipped = font.width(name) > textWidth
					? ComponentRenderUtils.clipText(name, font, textWidth) : name.getVisualOrderText();
				graphics.text(font, clipped, x + HEIGHT, y + 7, -1);
				graphics.text(font, duration, x + HEIGHT, y + 16, -8355712);
			}
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(effect.getEffect()), x + 7, y + 7, 18, 18);
			y += step;
		}
	}

	private static Component name(MobEffectInstance effect) {
		MutableComponent name = effect.getEffect().value().getDisplayName().copy();
		if (effect.getAmplifier() >= 1 && effect.getAmplifier() <= 9) {
			name.append(CommonComponents.SPACE).append(Component.translatable("enchantment.level." + (effect.getAmplifier() + 1)));
		}
		return name;
	}
}
