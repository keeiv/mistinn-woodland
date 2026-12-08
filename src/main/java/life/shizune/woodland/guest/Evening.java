package life.shizune.woodland.guest;

import java.util.Locale;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Evenings that are more than tea. Each begins when somebody rings the bell with the right small thing in hand. */
public enum Evening {
	/** 落葉夜: every tree lets go of a few. */
	LEAVES("leaf_wreath"),
	/** 雪鈴夜: snow that is not cold. */
	SNOW("snow_bell"),
	/** 火花夜: sparks over the pond. */
	SPARKS("spark_stick"),
	/** 水燈夜: paper boats with a light in them. */
	BOATS("paper_boat_lantern"),
	/** 合唱夜: everybody sings the one note that is theirs. */
	SONG("song_sheet");

	/** Hours it goes on for, however late it began. */
	private static final double LASTS = 2.0;

	/** The item that calls it. */
	public final String item;

	Evening(final String item) {
		this.item = item;
	}

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	/** What is on tonight; null on an ordinary evening. */
	public static @Nullable Evening now(final Level level) {
		Ledger valley = Valley.of(level);
		double since = Almanac.hour(level) - valley.count("evehour") / 100.0;
		boolean on = valley.count("eveday") == Almanac.day(level) + 1 && since >= -0.01 && (since < LASTS || Rounds.teaHour(Almanac.hour(level)));
		return on ? values()[valley.count("evening")] : null;
	}
}
