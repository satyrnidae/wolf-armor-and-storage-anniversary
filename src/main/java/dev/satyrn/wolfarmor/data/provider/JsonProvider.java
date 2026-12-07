// The base of the providers that write JSON that the game has no typed builder for. A subclass fills the sink in
// generate. The tier table and the model helpers in the data package build the JSON. Tags use the tag providers.
package dev.satyrn.wolfarmor.data.provider;

import com.google.gson.JsonElement;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

public abstract class JsonProvider implements DataProvider {
	private final PackOutput output;
	private final PackOutput.Target target;
	private final String name;

	protected JsonProvider(PackOutput output, PackOutput.Target target, String name) {
		this.output = output;
		this.target = target;
		this.name = name;
	}

	/** Writes the files of the provider. */
	protected abstract void generate(Sink sink);

	@Override
	public final CompletableFuture<?> run(CachedOutput cache) {
		List<CompletableFuture<?>> saves = new ArrayList<>();
		this.generate(new Sink(cache, saves));
		return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
	}

	@Override
	public final String getName() {
		return this.name;
	}

	/** The place where a provider puts its files. */
	protected final class Sink {
		private final CachedOutput cache;
		private final List<CompletableFuture<?>> saves;

		private Sink(CachedOutput cache, List<CompletableFuture<?>> saves) {
			this.cache = cache;
			this.saves = saves;
		}

		/** Saves the file {@code <pack>/<namespace>/<kind>/<path>.json}. */
		public void save(String kind, String namespace, String path, JsonElement json) {
			PackOutput.PathProvider provider = JsonProvider.this.output.createPathProvider(JsonProvider.this.target, kind);
			this.saves.add(DataProvider.saveStable(this.cache, json,
				provider.json(Identifier.fromNamespaceAndPath(namespace, path))));
		}

		/** Saves a file in the namespace folder of the pack, for example sounds.json. */
		public void saveInNamespace(String namespace, String file, JsonElement json) {
			Path path = JsonProvider.this.output.getOutputFolder(JsonProvider.this.target).resolve(namespace).resolve(file);
			this.saves.add(DataProvider.saveStable(this.cache, json, path));
		}
	}
}
