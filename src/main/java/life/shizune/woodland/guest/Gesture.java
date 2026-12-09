package life.shizune.woodland.guest;

import java.util.Locale;
import org.jspecify.annotations.Nullable;

/** Something said without words. How many ticks it takes; those without an end last until one moves. */
public enum Gesture {
	WAVE(44), BOW(40), CLAP(50), SIT(0), LIE(0), DANCE(120), THINK(70), LAUGH(50), POINT(50), STRETCH(56);

	public final int ticks;

	Gesture(final int ticks) {
		this.ticks = ticks;
	}

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public static @Nullable Gesture byId(final String id) {
		for (Gesture gesture : values()) {
			if (gesture.id().equals(id)) {
				return gesture;
			}
		}
		return null;
	}

	/** What somebody answers it with. */
	Gesture answer() {
		return switch (this) {
			case CLAP -> BOW;
			case LIE -> SIT;
			case POINT -> THINK;
			default -> this;
		};
	}
}
