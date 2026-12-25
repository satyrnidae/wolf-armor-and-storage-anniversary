// Writes one give function for each tier, /function wolfarmor:give/<tier>. A function is a text file, so the JSON
// providers cannot write it. The function runs loot give on the loot table of the tier, so the stack has one source.
package dev.satyrn.wolfarmor.data;

import com.google.common.hash.Hashing;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

public final class GiveFunctionProvider implements DataProvider {
	private final PackOutput.PathProvider functions;

	public GiveFunctionProvider(PackOutput output) {
		this.functions = output.createPathProvider(PackOutput.Target.DATA_PACK, "function");
	}

	// Deprecation ignored because sha1 is not used in a security-critical context.
	@SuppressWarnings("deprecation")
	@Override
	public CompletableFuture<?> run(CachedOutput cache) {
		return CompletableFuture.allOf(ArmorTiers.TIERS.stream().map(tier -> CompletableFuture.runAsync(() -> {
			Path path = this.functions.file(Identifier.fromNamespaceAndPath("wolfarmor", "give/" + tier.id()), "mcfunction");
			byte[] bytes = ("loot give @s loot wolfarmor:item/" + tier.item() + "\n").getBytes(StandardCharsets.UTF_8);
			try {
				cache.writeIfNeeded(path, bytes, Hashing.sha1().hashBytes(bytes));
			} catch (IOException e) {
				throw new UncheckedIOException("Failed to save file to " + path, e);
			}
		}, Util.backgroundExecutor().forName("giveFunction"))).toArray(CompletableFuture[]::new));
	}

	@Override
	public String getName() {
		return "Wolf Armor give functions";
	}
}
