// Draws the stats of a wolf under its name tag, as the legacy mod did. The stats are the armor, the hearts and the
// food. They face the camera and show through blocks. Each icon is a sprite of the gui atlas on a quad. The container
// of a heart goes under its fill.
package dev.satyrn.wolfarmor.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.satyrn.wolfarmor.client.renderer.entity.state.WolfStatusView;
import dev.satyrn.wolfarmor.network.WolfStatus;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class WolfStatusRenderer {
	private static final int ICON = 9;
	private static final int STEP = 8;
	private static final int PER_ROW = 10;
	/** The width of a bar of 10 icons in units. */
	private static final int BAR = (PER_ROW - 1) * STEP + ICON;
	/** The size of a unit in blocks. The name tag uses 0.025. */
	private static final float SCALE = 0.01F;
	/** The distance of the stats from the name tag, in units, if the wolf shows a name tag. */
	private static final int BELOW_NAME = 22;
	private static final int FULL_BRIGHT = 15728880;

	private WolfStatusRenderer() {
	}

	private static TextureAtlasSprite sprite(Identifier id) {
		return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(id);
	}

	/** The pose is at the entity. The attachment is the name tag point of the wolf. */
	public static void submit(WolfStatusView view, Vec3 attachment, PoseStack pose, SubmitNodeCollector collector,
		CameraRenderState camera) {
		pose.pushPose();
		pose.translate(attachment.x, attachment.y + 0.5, attachment.z);
		pose.rotate(camera.orientation);
		pose.scale(SCALE, -SCALE, SCALE);
		collector.submitCustomGeometry(pose, RenderTypes.textSeeThrough(Sheets.GUI_SHEET), (last, buffer) -> {
			int y = view.nameShown() ? BELOW_NAME : 0;
			int x = -BAR / 2;
			if (view.armor() > 0) {
				drawBar(last, buffer, WolfStatus.armorIcons(view.armor()), x, y);
				y += ICON + 1;
			}
			y = drawHearts(last, buffer, view, x, y);
			if (view.food() >= 0) {
				drawFood(last, buffer, view, x, y);
			}
		});
		pose.popPose();
	}

	private static void drawBar(PoseStack.Pose pose, VertexConsumer buffer, List<Identifier> icons, int x, int y) {
		for (int i = 0; i < icons.size(); i++) {
			quad(pose, buffer, icons.get(i), x + i * STEP, y);
		}
	}

	/**
	 * Draws the hearts. The health row is at the bottom and the absorption rows are above it. Returns the y under the
	 * hearts.
	 */
	private static int drawHearts(PoseStack.Pose pose, VertexConsumer buffer, WolfStatusView view, int x, int y) {
		int healthHearts = WolfStatus.healthHearts(view.maxHealth());
		int total = WolfStatus.totalHearts(view.maxHealth(), view.absorption());
		int rows = Mth.ceil(total / (float) PER_ROW);
		int rowStep = rows <= 1 ? ICON + 1 : Math.max(ICON + 1 - (rows - 2), 3);
		WolfStatus.Kind kind = WolfStatus.kind(view.effects());
		int regenIndex = (view.effects() & WolfStatus.REGENERATION) != 0 ? (int) view.age() % (healthHearts + 5) : -1;
		boolean shake = view.health() + view.absorption() <= WolfStatus.POINTS_PER_HEART;
		for (int index = total - 1; index >= 0; index--) {
			int ix = x + index % PER_ROW * STEP;
			int iy = y + (rows - 1 - index / PER_ROW) * rowStep;
			if (shake) {
				iy += ThreadLocalRandom.current().nextInt(2);
			}
			if (index < healthHearts && index == regenIndex) {
				iy -= 2;
			}
			quad(pose, buffer, WolfStatus.heart("", 0), ix, iy);
			int filled;
			String prefix;
			if (index < healthHearts) {
				filled = WolfStatus.quarters(view.health(), index);
				prefix = kind.prefix();
			} else {
				filled = WolfStatus.quarters(view.absorption(), index - healthHearts);
				prefix = WolfStatus.absorptionPrefix(kind);
			}
			if (filled > 0) {
				quad(pose, buffer, WolfStatus.heart(prefix, filled), ix, iy);
			}
		}
		return y + (rows - 1) * rowStep + ICON + 1;
	}

	/** Draws the food bar. It fills from the right, as the food bar of the HUD. */
	private static void drawFood(PoseStack.Pose pose, VertexConsumer buffer, WolfStatusView view, int x, int y) {
		String suffix = (view.effects() & WolfStatus.HUNGER) != 0 ? "_hunger" : "";
		boolean bounce = view.saturation() <= 0 && (int) view.age() % (view.food() * 3 + 1) == 0;
		for (int i = 0; i < PER_ROW; i++) {
			int iy = bounce ? y + ThreadLocalRandom.current().nextInt(3) - 1 : y;
			int ix = x + (PER_ROW - 1 - i) * STEP;
			quad(pose, buffer, Identifier.withDefaultNamespace("hud/food_empty" + suffix), ix, iy);
			if (i * 2 + 1 < view.food()) {
				quad(pose, buffer, Identifier.withDefaultNamespace("hud/food_full" + suffix), ix, iy);
			} else if (i * 2 + 1 == view.food()) {
				quad(pose, buffer, Identifier.withDefaultNamespace("hud/food_half" + suffix), ix, iy);
			}
		}
	}

	/** One icon: a square of 9 units with the sprite. The y axis points down. */
	private static void quad(PoseStack.Pose pose, VertexConsumer buffer, Identifier id, int x, int y) {
		TextureAtlasSprite sprite = sprite(id);
		float u0 = sprite.getU0();
		float u1 = sprite.getU1();
		float v0 = sprite.getV0();
		float v1 = sprite.getV1();
		vertex(pose, buffer, x, y + ICON, u0, v1);
		vertex(pose, buffer, x + ICON, y + ICON, u1, v1);
		vertex(pose, buffer, x + ICON, y, u1, v0);
		vertex(pose, buffer, x, y, u0, v0);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float u, float v) {
		buffer.addVertex(pose, x, y, 0.0F).setColor(-1).setUv(u, v).setLight(FULL_BRIGHT);
	}
}
