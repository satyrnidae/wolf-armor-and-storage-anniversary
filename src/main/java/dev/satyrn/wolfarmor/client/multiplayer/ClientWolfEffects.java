// The active effects of a wolf, as the server last sent them, by entity id. The server sends them once each second
// while the wolf menu is open. The time left counts down on the client between two payloads.
package dev.satyrn.wolfarmor.client.multiplayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

public final class ClientWolfEffects {
	private record Entry(List<MobEffectInstance> effects, long receivedAt) {
	}

	private static final Map<Integer, Entry> WOLVES = new HashMap<>();

	private ClientWolfEffects() {
	}

	public static void set(int wolfId, List<MobEffectInstance> effects, long gameTime) {
		WOLVES.put(wolfId, new Entry(List.copyOf(effects), gameTime));
	}

	/** The effects with the time left reduced by the age of the payload. The list does not include an expired effect. */
	public static List<MobEffectInstance> get(int wolfId, long gameTime) {
		Entry entry = WOLVES.get(wolfId);
		List<MobEffectInstance> result = new ArrayList<>();
		if (entry == null) {
			return result;
		}
		int age = (int) Math.max(0L, gameTime - entry.receivedAt);
		for (MobEffectInstance effect : entry.effects) {
			int left = effect.isInfiniteDuration() ? effect.getDuration() : effect.getDuration() - age;
			if (left > 0 || effect.isInfiniteDuration()) {
				result.add(new MobEffectInstance(effect.getEffect(), left, effect.getAmplifier(), effect.isAmbient(),
					effect.isVisible()));
			}
		}
		return result;
	}

	public static boolean has(int wolfId, long gameTime, Holder<MobEffect> effect) {
		for (MobEffectInstance instance : get(wolfId, gameTime)) {
			if (instance.is(effect)) {
				return true;
			}
		}
		return false;
	}

	/** Called when the wolf unloads, so the next load does not show stale data. */
	public static void remove(int wolfId) {
		WOLVES.remove(wolfId);
	}

	/** Called when the client leaves a world. Entity ids are only unique inside one world. */
	public static void clear() {
		WOLVES.clear();
	}
}
