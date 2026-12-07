// Marks the render of a wolf in a GUI preview. The world render shows a name tag and the stats of a wolf. A preview
// never shows them. The screen runs the preview inside a scope, and the render state hooks read the scope.
package dev.satyrn.wolfarmor.client.renderer.entity;

public final class WolfPreview {
	private static int depth;

	private WolfPreview() {
	}

	/** Returns true if the game thread is inside a preview scope. */
	public static boolean active() {
		return depth > 0;
	}

	/** Runs the body inside a preview scope. The scope ends if the body throws. */
	public static void run(Runnable body) {
		depth++;
		try {
			body.run();
		} finally {
			depth--;
		}
	}
}
