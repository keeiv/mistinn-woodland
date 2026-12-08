package life.shizune.woodland.time;

import life.shizune.woodland.state.Valley;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * The season as the land wears it. Colours and weather are asked for in places that know no world, so it is kept here
 * by whichever side is running; outside the valley there is none, and everything is as the game has it.
 */
public final class Turning {
	private static volatile @Nullable Season now;

	private Turning() {
	}

	public static @Nullable Season now() {
		return now;
	}

	/** How much of the light bad weather takes, against what it takes elsewhere. */
	public static float gloom() {
		Season season = now;
		return season == null ? 1.0F : season == Season.WINTER ? 0.25F : 0.65F;
	}

	/** Looks at the world's ledger; true if the season is another one than before. */
	public static boolean look(final @Nullable Level level) {
		Season season = level != null && Valley.of(level).has("made") ? Almanac.season(level) : null;
		boolean turned = season != now;
		now = season;
		return turned;
	}
}
