package life.shizune.woodland.guest;

import java.util.List;
import java.util.Locale;
import java.util.Random;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Places;
import life.shizune.woodland.world.Renewal;
import life.shizune.woodland.world.Zone;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * 今天的小事. On about one day in two something small is different from the morning on, and everybody is told at six:
 * Burr has a corner of the stall cheaper, one part of the valley is busier with fish and small creatures, Kettle hands
 * round a taste of something at the fire (and how to make it, if it was one only a bottle tells of), or the wind has
 * blown in twice as many things to pick up. What falls on a day follows from the day alone, so the notebook knows it as
 * well as the valley does; the same thing never comes two days running, and a contest day is left to the contest.
 */
public final class Happenings {
	/** From when the day's happening is told. */
	public static final double FROM = 6.0;
	/** What Burr asks on a cheap day, out of a hundred. */
	private static final int SALE = 80;
	/** The hours the two keen ones spend where it is busy. */
	private static final double GATHER_FROM = 9.0;
	private static final double GATHER_TO = 16.0;

	/** The small things that can happen. */
	public enum Kind {
		SALE, LIVELY, TASTING, WINDY;

		public String id() {
			return this.name().toLowerCase(Locale.ROOT);
		}
	}

	private Happenings() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 50 && Renewal.valley(server) && Valley.of(server).has(Valley.RUNG)) {
				server.getPlayerList().getPlayers().forEach(Happenings::look);
			}
		});
	}

	/** What is different today, if anything; null before six and on ordinary days. */
	public static @Nullable Kind today(final Level level) {
		return Almanac.hour(level) >= FROM ? on(level, Almanac.day(level)) : null;
	}

	/**
	 * What falls on a given day, from six in the morning. The draw and the rule against the same thing twice running
	 * follow from the days alone; only whether it can happen looks at the valley, and since neighbours never leave and
	 * parts never close, what is foretold the day before still comes.
	 */
	public static @Nullable Kind on(final Level level, final int day) {
		Kind kind = drawn(day);
		if (kind == null || kind == drawn(day - 1)) {
			return null;
		}
		Ledger valley = Valley.of(level);
		boolean can = valley.has(Valley.RUNG) && switch (kind) {
			case SALE -> GuestKind.BURR.here(valley);
			case LIVELY -> busy(day).ordinal() < Valley.parts(valley);
			case TASTING -> GuestKind.KETTLE.here(valley);
			case WINDY -> true;
		};
		return can ? kind : null;
	}

	/** The day's draw, before whether it can happen. */
	private static @Nullable Kind drawn(final int day) {
		if (Math.floorMod(day, Almanac.DAYS_IN_SEASON) + 1 == Contest.DAY) {
			return null;
		}
		Random random = new Random(day * 6271L + 17L);
		return random.nextInt(2) == 0 ? null : Kind.values()[random.nextInt(Kind.values().length)];
	}

	/** Whether the given happening ("sale", "lively", "tasting") is today's. */
	public static boolean is(final Level level, final String id) {
		Kind kind = today(level);
		return kind != null && kind.id().equals(id);
	}

	/** Which part of the valley is busy today; null when none is. */
	public static @Nullable Zone lively(final Level level) {
		return today(level) == Kind.LIVELY ? busy(Almanac.day(level)) : null;
	}

	/** Which part of the valley would be busy on a given day, were it a busy day: drawn from them all, open or not. */
	public static Zone busy(final int day) {
		return Zone.values()[new Random(day * 3571L).nextInt(Zone.values().length)];
	}

	/**
	 * Where the two who most like fish and small creatures spend the middle of a busy day: on dry ground in the middle of
	 * the busy part, Longreed nearer, Frond a step further; null for the others, at other hours, or with nowhere to stand.
	 */
	public static @Nullable BlockPos gather(final GuestKind kind, final Level level) {
		int place = kind == GuestKind.LONGREED ? 0 : kind == GuestKind.FROND ? 1 : -1;
		Zone zone = lively(level);
		double hour = Almanac.hour(level);
		if (place < 0 || zone == null || hour < GATHER_FROM || hour >= GATHER_TO || !kind.here(Valley.of(level))) {
			return null;
		}
		BlockPos middle = new BlockPos(zone.x, 0, zone.z);
		if (!level.hasChunkAt(middle)) {
			return null;
		}
		List<BlockPos> free = Contest.standable(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, middle));
		return place < free.size() ? free.get(place) : null;
	}

	/** How many times the usual number of things lie about to be picked up today. */
	public static int blown(final Level level) {
		return today(level) == Kind.WINDY ? 2 : 1;
	}

	/** What a ware costs today. */
	public static int price(final Level level, final int price) {
		return today(level) == Kind.SALE ? Math.max(1, price * SALE / 100) : price;
	}

	/** In the morning, tells what is different; at tea on a tasting day, Kettle's dish for whoever sits by the fire. */
	private static void look(final ServerPlayer player) {
		Level level = player.level();
		Kind kind = today(level);
		if (kind == null) {
			return;
		}
		int today = Almanac.day(level) + 1;
		Ledger person = Valley.of(player);
		if (person.count("happen/told") != today) {
			Valley.change(player, l -> l.with("happen/told", today));
			Zone zone = lively(level);
			Show.notice(player, Component.translatable("message.woodland.happen." + kind.id(),
				zone == null ? "" : Component.translatable("place.woodland." + zone.getSerializedName())));
		}
		if (kind == Kind.TASTING && Rounds.teaHour(Almanac.hour(level)) && person.count("happen/tasted") != today
			&& player.blockPosition().closerThan(Places.FIRE, 8.0)) {
			// a dish only found out from a bottle comes first, and once tasted its making is known
			List<Goods.Recipe> unknown = Kitchen.DISHES.stream().filter(r -> !r.known(person)).toList();
			List<Goods.Recipe> from = unknown.isEmpty() ? Kitchen.DISHES : unknown;
			Goods.Recipe recipe = from.get(new Random(today * 131L).nextInt(from.size()));
			Item dish = recipe.result();
			Valley.change(player, l -> {
				Ledger tasted = l.with("happen/tasted", today).with("tasted", l.count("tasted") + 1);
				return unknown.isEmpty() ? tasted : tasted.with("recipe/" + Goods.id(dish));
			});
			Story.give(player, new ItemStack(dish));
			Show.notice(player, Component.translatable("message.woodland.happen.tasted", new ItemStack(dish).getHoverName()));
			if (!unknown.isEmpty()) {
				Show.notice(player, Component.translatable("message.woodland.happen.learned", new ItemStack(dish).getHoverName()));
			}
		}
	}
}
