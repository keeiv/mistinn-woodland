package life.shizune.woodland.guest;

import java.util.List;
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
	WHORL(Places.DESK.offset(1, 0, 3), 0, "book_pile", 0.5F, List.of(Wish.SHOW, Wish.FURNISH, Wish.PARCEL), List.of("fern_stand", "paper_lamp", "indigo_cushion", "rug_rings")),
	/** 栗伯, a badger in a chestnut burr: keeps the stall. */
	BURR(Places.STALL.offset(0, 0, 2), 0, "moon_walnut", 0.561F, List.of(Wish.FIND, Wish.FURNISH, Wish.PARCEL), List.of("rust_armchair", "coat_rack", "candle_dish", "umbrella_stand")),
	/** 年輪, a hare with tree rings in its ears: the carpenter. */
	RINGLET(Places.WORKSHOP, 2, "branch", 0.63F, List.of(Wish.HIDE, Wish.FURNISH, Wish.SHOW), List.of("pale_table", "garden_bench", "toy_boat", "acorn_stool")),
	/** 葦長, a heron half gone to reeds: fishes, or stands there. */
	LONGREED(Places.LANDING, 2, "dry_reed", 0.749F, List.of(Wish.FIND, Wish.SHOW), List.of()),
	/** 葉甲, a pangolin scaled with leaves: the gardener. */
	FROND(Places.GARDEN, 3, "cloud_clover", 0.841F, List.of(Wish.HIDE, Wish.SHOW, Wish.PARCEL), List.of()),
	/** 小灶, a salamander with embers down its back: makes the tea. */
	KETTLE(Places.TEAHOUSE, 3, "river_clay", 1.0F, List.of(Wish.FIND, Wish.FURNISH, Wish.PARCEL), List.of("tea_table", "moss_cushion", "fruit_bowl", "rug_round")),
	/** 夜信, a moth folded like a letter: carries the post, at night. */
	NIGHTPOST(Places.POST, 4, "blank_feather", 1.122F, List.of(Wish.FIND, Wish.SHOW, Wish.PARCEL), List.of()),
	/** 雨琴, a frog with a rain drum on its back: plays. */
	PATTER(Places.STAGE, 5, "echo_shell", 1.26F, List.of(Wish.HIDE, Wish.FIND, Wish.FURNISH), List.of("rain_drum", "mushroom_stool", "wind_chime", "mushroom_lamp")),
	/** 和音, who kept the bell before. */
	HARMONY(Places.BELL.offset(2, -2, 3), 99, "plum_tea", 1.498F, List.of(Wish.SHOW, Wish.HIDE, Wish.PARCEL), List.of());

	/** Where it spends its day. */
	public final BlockPos place;
	/** How many parts of the valley the bell must carry over before it comes. */
	private final int parts;
	/** The thing it is fondest of. */
	public final String favourite;
	/** Its note. */
	public final float pitch;
	/** What it may ask for, besides wanting something brought. */
	final List<Wish> wishes;
	/** The furniture it would like to have about the place. */
	final List<String> pieces;

	GuestKind(final BlockPos place, final int parts, final String favourite, final float pitch, final List<Wish> wishes, final List<String> pieces) {
		this.place = place;
		this.parts = parts;
		this.favourite = favourite;
		this.pitch = pitch;
		this.wishes = wishes;
		this.pieces = pieces;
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
