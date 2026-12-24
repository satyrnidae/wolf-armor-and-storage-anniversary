// Checks that the quiver model bakes and has the parts of QuiverParts. Plain model classes, so no game
// bootstrap runs.
package dev.satyrn.wolfarmor.client.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.satyrn.wolfarmor.world.entity.QuiverParts;
import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

class QuiverModelTest {
	@Test
	void theModelHasEachPartOfTheTable() {
		ModelPart root = QuiverModel.createLayer().bakeRoot();
		for (QuiverParts.Part part : QuiverParts.ALL) {
			ModelPart parent = part.group().isEmpty() ? root : root.getChild(part.group());
			assertTrue(parent.hasChild(part.name()), part.name());
		}
		for (QuiverModel.Pass pass : QuiverModel.Pass.values()) {
			new QuiverModel(QuiverModel.createLayer().bakeRoot(), pass);
		}
	}
}
