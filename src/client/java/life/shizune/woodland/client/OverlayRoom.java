package life.shizune.woodland.client;

/** How much room the line above the hotbar takes up, so that a tale told over it keeps clear. */
public final class OverlayRoom {
	private static int taken;

	private OverlayRoom() {
	}

	/** Called while that line is drawn, with how many rows it has. */
	public static void take(final int rows) {
		taken = rows;
	}

	/** The rows drawn in this frame; forgotten once asked for. */
	static int rows() {
		int rows = taken;
		taken = 0;
		return rows;
	}
}
