// Writes sounds.json. The wolf howl is an own sound event, because minecraft:entity.wolf.howl no longer exists.
// The audio files are hand made.
package dev.satyrn.wolfarmor.data.provider.client;

import static dev.satyrn.wolfarmor.data.WolfTiers.obj;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.satyrn.wolfarmor.data.provider.JsonProvider;
import java.util.List;
import net.minecraft.data.PackOutput;

public final class WolfSoundDefinitionsProvider extends JsonProvider {
	/** The names of the howl sound files in assets/wolfarmor/sounds/wolf. */
	private static final List<String> HOWLS = List.of("howl1", "howl2");

	public WolfSoundDefinitionsProvider(PackOutput output) {
		super(output, PackOutput.Target.RESOURCE_PACK, "Wolf Armor sound definitions");
	}

	@Override
	protected void generate(Sink sink) {
		JsonArray sounds = new JsonArray();
		HOWLS.forEach(name -> sounds.add("wolfarmor:wolf/" + name));
		JsonObject howl = obj("subtitle", "subtitles.wolfarmor.wolf_howl", "sounds", sounds);
		// sounds.json is in the namespace folder, not in a kind folder.
		sink.saveInNamespace("wolfarmor", "sounds.json", obj("wolf.howl", howl));
	}
}
