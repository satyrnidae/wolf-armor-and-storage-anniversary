// Checks that the quiver model bakes and has the parts of quiver_generic_model.bbmodel. Plain model classes, so no game
// bootstrap runs.
package dev.satyrn.wolfarmor.client.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

class QuiverModelTest {
	@Test
	void theModelHasTheQuiverTheStrapAndThreeArrows() {
		ModelPart root = QuiverModel.createLayer().bakeRoot();
		assertTrue(root.hasChild("quiver"));
		assertTrue(root.hasChild("strap"));
		assertTrue(root.hasChild("arrow"));
		assertTrue(root.hasChild("arrow2"));
		assertTrue(root.hasChild("arrow3"));
		assertTrue(root.getChild("arrow3").hasChild("arrow3_shaft_ns"));
		assertTrue(root.getChild("arrow3").hasChild("arrow3_tip_we"));
		assertTrue(root.getChild("arrow3").hasChild("arrow3_back"));
		for (QuiverModel.Pass pass : QuiverModel.Pass.values()) {
			new QuiverModel(QuiverModel.createLayer().bakeRoot(), pass);
		}
	}
}
