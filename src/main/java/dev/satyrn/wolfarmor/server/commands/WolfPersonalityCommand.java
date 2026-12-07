// The command "/wolfarmor personality <value>" sets the personality of the wolf that the player looks at. Only the
// owner of a tamed adult wolf may use it. The command is server code and registers nothing in a game registry, so a
// client without the mod can use it. The values are literal words, so the client needs no custom argument type.
package dev.satyrn.wolfarmor.server.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfPersonality;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfStorage;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class WolfPersonalityCommand {
	/** The distance in blocks at which the player can pick a wolf. */
	private static final double REACH = 6.0D;

	private WolfPersonalityCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> personality = Commands.literal("personality");
		for (WolfPersonality value : WolfPersonality.values()) {
			personality.then(Commands.literal(value.id()).executes(context -> set(context.getSource(), value)));
		}
		dispatcher.register(Commands.literal("wolfarmor").then(personality));
	}

	private static int set(CommandSourceStack source, WolfPersonality value) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		if (!WolfConfig.personalities) {
			source.sendFailure(Component.literal("Wolf personalities are turned off in the config."));
			return 0;
		}
		Wolf wolf = lookedAt(player);
		if (wolf == null) {
			source.sendFailure(Component.literal("Look at a wolf."));
			return 0;
		}
		if (!wolf.isTame() || wolf.isBaby()) {
			source.sendFailure(Component.literal("Only a tamed adult wolf has a personality."));
			return 0;
		}
		if (!wolf.isOwnedBy(player)) {
			source.sendFailure(Component.literal("Only the owner can set the personality of this wolf."));
			return 0;
		}
		WolfStorage.of(wolf).personality = value;
		// The old target may not fit the new personality. The wolf picks a new one if it needs it.
		wolf.setTarget(null);
		source.sendSuccess(() -> Component.literal("The personality of the wolf is now " + value.id() + "."), false);
		return 1;
	}

	/** The wolf in the line of sight of the player, or null. */
	private static Wolf lookedAt(ServerPlayer player) {
		Vec3 start = player.getEyePosition();
		Vec3 end = start.add(player.getLookAngle().scale(REACH));
		AABB box = player.getBoundingBox().expandTowards(player.getLookAngle().scale(REACH)).inflate(1.0D);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, start, end, box,
			entity -> entity instanceof Wolf && !entity.isSpectator(), REACH * REACH);
		if (hit == null || !(hit.getEntity() instanceof Wolf wolf)) {
			return null;
		}
		// A block between the player and the wolf hides the wolf.
		BlockHitResult block = player.level().clip(new ClipContext(start, hit.getLocation(), ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE, player));
		return block.getType() == HitResult.Type.MISS ? wolf : null;
	}
}
