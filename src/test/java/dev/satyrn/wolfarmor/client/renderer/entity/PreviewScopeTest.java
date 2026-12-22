// Checks the preview scope. The scope marks the wolf of a GUI preview, so the overlays of the world render are skipped.
// Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.client.renderer.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class PreviewScopeTest {
	@Test
	void inactiveOutsideScope() {
		assertFalse(PreviewScope.active());
	}

	@Test
	void activeInsideScope() {
		AtomicBoolean seen = new AtomicBoolean();
		PreviewScope.run(() -> seen.set(PreviewScope.active()));
		assertTrue(seen.get());
		assertFalse(PreviewScope.active());
	}

	@Test
	void overlaysShowOnlyOutsideScope() {
		AtomicBoolean inside = new AtomicBoolean(true);
		PreviewScope.run(() -> inside.set(PreviewScope.showsOverlays()));
		assertFalse(inside.get());
		assertTrue(PreviewScope.showsOverlays());
	}

	@Test
	void nestedScopeStaysActiveUntilOuterEnds() {
		AtomicBoolean afterInner = new AtomicBoolean();
		PreviewScope.run(() -> {
			PreviewScope.run(() -> {
			});
			afterInner.set(PreviewScope.active());
		});
		assertTrue(afterInner.get());
		assertFalse(PreviewScope.active());
	}

	@Test
	void scopeEndsWhenTheBodyThrows() {
		assertThrows(IllegalStateException.class, () -> PreviewScope.run(() -> {
			throw new IllegalStateException();
		}));
		assertFalse(PreviewScope.active());
	}
}
