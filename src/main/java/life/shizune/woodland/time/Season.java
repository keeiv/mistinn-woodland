package life.shizune.woodland.time;

/** The four seasons. */
public enum Season {
	SPRING('s'), SUMMER('u'), AUTUMN('a'), WINTER('w');

	/** The letter it goes by in the species list. */
	public final char letter;

	Season(final char letter) {
		this.letter = letter;
	}
}
