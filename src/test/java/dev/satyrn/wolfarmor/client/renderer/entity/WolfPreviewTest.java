// Checks the preview scope. The scope marks the wolf of a GUI preview, so the overlays of the world render are skipped.
// Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.client.renderer.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class WolfPreviewTest {
	@Test
	void inactiveOutsideScope() {
		assertFalse(WolfPreview.active());
	}

	@Test
	void activeInsideScope() {
		AtomicBoolean seen = new AtomicBoolean();
		WolfPreview.run(() -> seen.set(WolfPreview.active()));
		assertTrue(seen.get());
		assertFalse(WolfPreview.active());
	}

	@Test
	void overlaysShowOnlyOutsideScope() {
		AtomicBoolean inside = new AtomicBoolean(true);
		WolfPreview.run(() -> inside.set(WolfPreview.showsOverlays()));
		assertFalse(inside.get());
		assertTrue(WolfPreview.showsOverlays());
	}

	@Test
	void nestedScopeStaysActiveUntilOuterEnds() {
		AtomicBoolean afterInner = new AtomicBoolean();
		WolfPreview.run(() -> {
			WolfPreview.run(() -> {
			});
			afterInner.set(WolfPreview.active());
		});
		assertTrue(afterInner.get());
		assertFalse(WolfPreview.active());
	}

	@Test
	void scopeEndsWhenTheBodyThrows() {
		assertThrows(IllegalStateException.class, () -> WolfPreview.run(() -> {
			throw new IllegalStateException();
		}));
		assertFalse(WolfPreview.active());
	}
}
