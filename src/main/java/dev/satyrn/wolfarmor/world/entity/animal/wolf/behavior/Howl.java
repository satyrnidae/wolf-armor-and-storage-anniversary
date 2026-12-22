// Wild wolves howl on full moon nights. A port of EntityAIWolfHowl of the 1.12.2 mod, and of howl.mcb of the datapack.
// The howl is an own sound event, because minecraft:entity.wolf.howl no longer exists. sounds.json of the resource pack
// defines the sound, so the mod registers nothing. A client without the resource pack hears nothing.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class Howl {
	private static final Holder<SoundEvent> HOWL = Holder.direct(
		SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("wolfarmor", "wolf.howl")));
	/** One full moon cycle is 8 days. The night half of the first day has the full moon. */
	private static final long CYCLE = 192000L;
	private static final long NIGHT_START = 13000L;
	private static final long NIGHT_END = 23000L;
	/** The timer counts seconds, and the wolf checks it once per second. */
	private static final int CHECK_INTERVAL = 20;

	private Howl() {
	}

	/** Runs once per tick on a server for each wolf. A tamed wolf and a wolf with an owner never howl. */
	public static void tick(Wolf wolf, ServerLevel level, WolfData data) {
		if (!WolfConfig.howl || wolf.tickCount % CHECK_INTERVAL != 0) {
			return;
		}
		if (wolf.isTame() || wolf.getOwnerReference() != null || !fullMoonNight(level)) {
			// The 1.12.2 mod rolled the timer again when the conditions lapsed, so a timer does not outlive the night.
			data.howlTimer = -1;
			return;
		}
		if (data.howlTimer < 0) {
			data.howlTimer = newTimer(wolf.getRandom());
			return;
		}
		if (--data.howlTimer <= 0) {
			howl(wolf, level);
			data.howlTimer = newTimer(wolf.getRandom());
		}
	}

	/** Moon phase 0 is the full moon. The clock is the overworld clock, as in the datapack predicate. */
	public static boolean fullMoonNight(ServerLevel level) {
		long time = level.getOverworldClockTime() % CYCLE;
		return time >= NIGHT_START && time <= NIGHT_END;
	}

	/** 15 seconds and 4 times 0 to 29 seconds, the same spread as 300 + 4 x rand(600) ticks. */
	static int newTimer(RandomSource random) {
		int seconds = 15;
		for (int i = 0; i < 4; i++) {
			seconds += random.nextInt(30);
		}
		return seconds;
	}

	/** The pitch is 0.75 to 1.0 in 5 steps for an adult, and 0.75 to 2.0 in 6 steps for a pup. */
	static float pitch(RandomSource random, boolean baby) {
		return baby ? 0.75F + random.nextInt(6) * 0.25F : 0.75F + random.nextInt(5) * 0.0625F;
	}

	private static void howl(Wolf wolf, ServerLevel level) {
		level.playSound(null, wolf.getX(), wolf.getY(), wolf.getZ(), HOWL, SoundSource.NEUTRAL, 5.0F,
			pitch(wolf.getRandom(), wolf.isBaby()));
	}
}
