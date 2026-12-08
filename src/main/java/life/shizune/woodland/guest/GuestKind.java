package life.shizune.woodland.guest;

import java.util.Locale;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Places;
import net.minecraft.core.BlockPos;

/**
 * Everybody who lives in the valley. The fog took their names, so the forest lent each of them one of its own words and
 * a shape to go with it. Each keeps one note the old keeper used to hum, as a pitch of the same short tune.
 */
public enum GuestKind {
	/** 蝸卷, a snail whose shell is a paper scroll: keeps the House of Names. */
	WHORL(Places.DESK.offset(1, 0, 3), 0, "book_pile", 0.5F),
	/** 栗伯, a badger in a chestnut burr: keeps the stall. */
	BURR(Places.STALL.offset(0, 0, 2), 0, "moon_walnut", 0.561F),
	/** 年輪, a hare with tree rings in its ears: the carpenter. */
	RINGLET(Places.WORKSHOP, 2, "branch", 0.63F),
	/** 葦長, a heron half gone to reeds: fishes, or stands there. */
	LONGREED(Places.LANDING, 2, "dry_reed", 0.749F),
	/** 葉甲, a pangolin scaled with leaves: the gardener. */
	FROND(Places.GARDEN, 3, "cloud_clover", 0.841F),
	/** 小灶, a salamander with embers down its back: makes the tea. */
	KETTLE(Places.TEAHOUSE, 3, "river_clay", 1.0F),
	/** 夜信, a moth folded like a letter: carries the post, at night. */
	NIGHTPOST(Places.POST, 4, "blank_feather", 1.122F),
	/** 雨琴, a frog with a rain drum on its back: plays. */
	PATTER(Places.STAGE, 5, "echo_shell", 1.26F),
	/** 和音, who kept the bell before. */
	HARMONY(Places.BELL.offset(2, -2, 3), 99, "plum_tea", 1.498F);

	/** Where it spends its day. */
	public final BlockPos place;
	/** How many parts of the valley the bell must carry over before it comes. */
	private final int parts;
	/** The thing it is fondest of. */
	public final String favourite;
	/** Its note. */
	public final float pitch;

	GuestKind(final BlockPos place, final int parts, final String favourite, final float pitch) {
		this.place = place;
		this.parts = parts;
		this.favourite = favourite;
		this.pitch = pitch;
	}

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	/** Whether it lives here yet. */
	public boolean here(final Ledger valley) {
		if (this == HARMONY) {
			return valley.has(Valley.HOME) || valley.has(Valley.FREE);
		}
		if (this == BURR && !valley.has(Valley.FREE)) {
			return valley.many("name/") > 0;
		}
		return Valley.parts(valley) >= this.parts;
	}

	/** Those who keep a note of the keeper's tune: everybody but herself. */
	public static int notes() {
		return values().length - 1;
	}

	public static GuestKind byId(final String id) {
		return valueOf(id.toUpperCase(Locale.ROOT));
	}
}
