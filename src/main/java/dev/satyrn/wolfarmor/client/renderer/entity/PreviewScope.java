// Marks the render of a wolf in a GUI preview. The world render shows a name tag and the stats of a wolf. A preview
// never shows them. The screen runs the preview inside a scope, and the render state hooks read the scope.
package dev.satyrn.wolfarmor.client.renderer.entity;

public final class PreviewScope {
	/** The depth of the scope of each thread. A scope of one thread never affects another thread. */
	private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

	private PreviewScope() {
	}

	/** Returns true if the game thread is inside a preview scope. */
	public static boolean active() {
		return DEPTH.get()[0] > 0;
	}

	/** Returns true if a wolf render may show the name tag and the stats. A preview never shows them. */
	public static boolean showsOverlays() {
		return !active();
	}

	/** Runs the body inside a preview scope. The scope ends if the body throws. */
	public static void run(Runnable body) {
		int[] depth = DEPTH.get();
		depth[0]++;
		try {
			body.run();
		} finally {
			depth[0]--;
		}
	}
}
