// Copies the stats of a wolf into its render state when the player looks at the wolf, and draws them under the name
// tag. The extract hook decides if the wolf shows its stats in this frame. The draw hook runs where the game draws the
// name tag. In a GUI preview, the extract hook also clears the name tag and shows no stats.
package dev.satyrn.wolfarmor.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.satyrn.wolfarmor.client.multiplayer.ClientWolfStatus;
import dev.satyrn.wolfarmor.client.renderer.entity.WolfPreview;
import dev.satyrn.wolfarmor.client.renderer.entity.WolfStatusRenderer;
import dev.satyrn.wolfarmor.client.renderer.entity.state.WolfStatusView;
import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.network.WolfStatusPayload;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class WolfStatusMixin {
	private WolfStatusMixin() {
	}

	/** The distance of the legacy mod, in blocks. */
	private static final double RANGE = 64.0D;

	@Mixin(WolfRenderer.class)
	public static class Extract {
		// full descriptor, the generic bridge method of the same name would match a bare one
		@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/animal/wolf/Wolf;"
				+ "Lnet/minecraft/client/renderer/entity/state/WolfRenderState;F)V",
			at = @At("TAIL")
		)
		private void wolfarmor_client$status(final Wolf entity, final WolfRenderState state, final float partialTicks,
			final CallbackInfo ci) {
			// A GUI preview shows neither the name tag nor the stats.
			boolean overlays = WolfPreview.showsOverlays();
			if (!overlays) {
				state.nameTag = null;
			}
			Minecraft minecraft = Minecraft.getInstance();
			boolean show = overlays &&WolfConfig.statusInNameplate && entity.isTame() && !minecraft.gameRenderer.gameRenderState().guiRenderState.isHudHidden
				&& minecraft.getEntityRenderDispatcher().crosshairPickEntity == entity
				&& state.distanceToCameraSq <= RANGE * RANGE;
			WolfStatusView view = null;
			if (show) {
				WolfStatusPayload sent = ClientWolfStatus.get(entity.getId());
				view = new WolfStatusView(Mth.ceil(entity.getHealth()), entity.getMaxHealth(),
					sent == null ? 0 : sent.absorption(), entity.getArmorValue(), sent == null ? -1 : sent.food(),
					sent == null ? 0 : sent.saturation(), sent == null ? 0 : sent.effects(), state.ageInTicks,
					state.nameTag != null);
			}
			((FabricRenderState) state).setData(WolfStatusView.KEY, view);
		}
	}

	@Mixin(EntityRenderer.class)
	public static class Draw {
		// The method is final and generic, so its descriptor has the erased state type.
		@Inject(
			method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"
				+ "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
				+ "Lnet/minecraft/client/renderer/state/level/CameraRenderState;I)V",
			at = @At("TAIL")
		)
		private void wolfarmor_client$drawStatus(final EntityRenderState state, final PoseStack poseStack,
			final SubmitNodeCollector collector, final CameraRenderState camera, final int offset, final CallbackInfo ci) {
			if (!(state instanceof WolfRenderState wolfState)) {
				return;
			}
			WolfStatusView view = ((FabricRenderState) wolfState).getData(WolfStatusView.KEY);
			if (view == null) {
				return;
			}
			Vec3 attachment = state.nameTagAttachment != null ? state.nameTagAttachment
				: new Vec3(0.0D, state.boundingBoxHeight, 0.0D);
			WolfStatusRenderer.submit(view, attachment, poseStack, collector, camera);
		}
	}
}
