package life.shizune.woodland.garden;

import java.util.Locale;
import java.util.Set;
import net.minecraft.util.RandomSource;

/** The colours a flower of the valley can have. Three can be bought; the rest have to be grown. */
public enum Hue {
	WHITE(2), RED(2), YELLOW(2), BLUE(8), PINK(5), ORANGE(5), PURPLE(10), NIGHT(18);

	/** Out of how many tries two alike bring forth something new. */
	private static final int SPORT = 6;

	/** What the shop pays for one. */
	public final int price;

	Hue(final int price) {
		this.price = price;
	}

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	/** The colour of a flower grown between two others. */
	public static Hue between(final Hue one, final Hue other, final RandomSource random) {
		if (one == other) {
			boolean sport = random.nextInt(SPORT) == 0;
			return sport && one == WHITE ? BLUE : sport && one == PURPLE ? NIGHT : one;
		}
		Set<Hue> both = Set.of(one, other);
		if (random.nextInt(3) > 0) {
			if (both.equals(Set.of(WHITE, RED))) {
				return PINK;
			}
			if (both.equals(Set.of(RED, YELLOW))) {
				return ORANGE;
			}
			if (both.equals(Set.of(RED, BLUE)) || both.equals(Set.of(PINK, BLUE))) {
				return PURPLE;
			}
		}
		return random.nextBoolean() ? one : other;
	}
}
