package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.time.Season;
import life.shizune.woodland.world.Renewal;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * 水邊會 and 草間會. On the fifth day of every season one of the neighbours keeps a notebook from morning until six in the
 * evening: in spring and autumn Frond writes down the small creatures caught in the grass, in summer and winter Longreed
 * the fish. Whatever somebody catches that day is written down by itself; the three finest different ones are added up,
 * the harder to come by the more, and at six the notebook is read out against three neighbours who took part too.
 * Everybody who came is thanked, and the best is given a cup to keep.
 */
public final class Contest {
	/** The day of the season it falls on. */
	public static final int DAY = 5;
	/** When the notebook is opened and read out. */
	public static final double OPENS = 6.0;
	public static final double READ = 18.0;
	/** How many catches count. */
	public static final int BEST = 3;
	/** What the places bring, first to last; anybody further down is given the last. */
	private static final int[] THANKS = {500, 250, 120, 60};
	/** Where those who take part may stand round the one keeping the notebook, nearest first. */
	private static final int[][] AROUND = {{-2, 2}, {2, 2}, {-2, -2}, {2, -2}, {0, 3}, {-3, 0}, {3, 0}, {0, -3}, {-4, 3}, {4, 3}, {-4, -3}, {4, -3}};

	/** Which of the two it is: what is caught, who keeps the notebook, and the cup. */
	public enum Kind {
		FISH(Species.Kind.FISH, GuestKind.LONGREED, "reed_cup"),
		INSECT(Species.Kind.INSECT, GuestKind.FROND, "moth_cup");

		public final Species.Kind caught;
		public final GuestKind host;
		public final String cup;

		Kind(final Species.Kind caught, final GuestKind host, final String cup) {
			this.caught = caught;
			this.host = host;
			this.cup = cup;
		}

		public String id() {
			return this == FISH ? "fish" : "insect";
		}

		public static Kind of(final Season season) {
			return season == Season.SUMMER || season == Season.WINTER ? FISH : INSECT;
		}
	}

	/** One who took part: a neighbour's name, or the one asking, the three caught and what they came to. */
	private record Entry(@Nullable GuestKind guest, int score, List<Species> caught) {
	}

	private Contest() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 30 && Renewal.valley(server) && Valley.of(server).has(Valley.RUNG)) {
				server.getPlayerList().getPlayers().forEach(Contest::look);
			}
		});
	}

	/** Which one falls today, whether or not the notebook is open yet; null on every other day. */
	public static @Nullable Kind today(final Level level) {
		Ledger valley = Valley.of(level);
		if (!valley.has(Valley.RUNG) || Almanac.dayOfSeason(level) != DAY) {
			return null;
		}
		Kind kind = Kind.of(Almanac.season(level));
		return kind.host.here(valley) ? kind : null;
	}

	/** Which one is being written down right now. */
	public static @Nullable Kind open(final Level level) {
		double hour = Almanac.hour(level);
		return hour >= OPENS && hour < READ ? today(level) : null;
	}

	/** Whether the notebook is open today for the given kind ("fish" or "insect"), or for either when none is named. */
	public static boolean running(final Level level, final String kind) {
		Kind open = open(level);
		return open != null && (kind.isEmpty() || open.id().equals(kind));
	}

	/** What somebody's three finest come to today; nought when they have caught nothing yet. */
	public static int score(final Level level, final Ledger person) {
		if (person.count("contest/at") != Almanac.day(level) + 1) {
			return 0;
		}
		return best(person).stream().mapToInt(Species::price).sum();
	}

	private static List<Species> best(final Ledger person) {
		List<Species> all = List.copyOf(Species.all());
		List<Species> best = new ArrayList<>();
		for (int i = 1; i <= BEST; i++) {
			int index = person.count("contest/" + i) - 1;
			if (index >= 0 && index < all.size()) {
				best.add(all.get(index));
			}
		}
		return best;
	}

	/** Something has been caught; on the day it is written down, and kept if it is among the finest three. */
	public static void caught(final ServerPlayer player, final Species species) {
		Kind kind = open(player.level());
		if (kind == null || species.kind() != kind.caught) {
			return;
		}
		Ledger person = Valley.of(player);
		int today = Almanac.day(player.level()) + 1;
		List<Species> best = person.count("contest/at") == today ? new ArrayList<>(best(person)) : new ArrayList<>();
		int before = best.stream().mapToInt(Species::price).sum();
		if (best.contains(species)) {
			return;
		}
		best.add(species);
		best.sort(Comparator.comparingInt(Species::price).reversed());
		List<Species> kept = best.subList(0, Math.min(BEST, best.size()));
		int after = kept.stream().mapToInt(Species::price).sum();
		if (after <= before) {
			return;
		}
		List<Species> all = List.copyOf(Species.all());
		Valley.change(player, l -> {
			Ledger next = l.with("contest/at", today).with("contest/kind", kind.ordinal()).with("contest/season", Almanac.season(player.level()).ordinal());
			for (int i = 1; i <= BEST; i++) {
				next = next.with("contest/" + i, i <= kept.size() ? all.indexOf(kept.get(i - 1)) + 1 : 0);
			}
			return next;
		});
		player.sendSystemMessage(Component.translatable("message.woodland.contest.noted", Component.translatable("guest.woodland." + kind.host.id()),
			Component.translatable("item.woodland." + species.id()), after), false);
	}

	/** Tells of the day in the morning, and reads out the notebook from six on, or whenever somebody comes back. */
	private static void look(final ServerPlayer player) {
		Level level = player.level();
		Ledger person = Valley.of(player);
		int today = Almanac.day(level) + 1;
		Kind kind = today(level);
		if (kind != null && Almanac.hour(level) >= OPENS - 1.0 && Almanac.hour(level) < READ && person.count("contest/told") != today) {
			Valley.change(player, l -> l.with("contest/told", today));
			player.sendSystemMessage(Component.translatable("message.woodland.contest.today." + kind.id(), Component.translatable("guest.woodland." + kind.host.id())), false);
		}
		// whether it rained while the notebook was open: only then may the others have caught what comes out in the rain
		if (open(level) != null && level.isRaining() && person.count("contest/wet") != today) {
			Valley.change(player, l -> l.with("contest/wet", today));
		}
		int at = person.count("contest/at");
		if (at > 0 && person.count("contest/read") != at && (today > at || Almanac.hour(level) >= READ)) {
			read(player, at);
		}
	}

	/** The notebook read out for somebody who took part on the given day (stored one late). */
	private static void read(final ServerPlayer player, final int at) {
		Ledger person = Valley.of(player);
		Kind kind = Kind.values()[Math.floorMod(person.count("contest/kind"), Kind.values().length)];
		List<Species> three = best(person);
		int mine = three.stream().mapToInt(Species::price).sum();
		Season season = Season.values()[Math.floorMod(person.count("contest/season"), Season.values().length)];
		List<Entry> entries = new ArrayList<>(rivals(Valley.of(player.level()), kind, season, at, person.count("contest/wet") == at));
		entries.add(new Entry(null, mine, three));
		entries.sort(Comparator.comparingInt(Entry::score).reversed().thenComparing(e -> e.guest() == null ? 0 : 1));
		int place = entries.indexOf(entries.stream().filter(e -> e.guest() == null).findFirst().orElseThrow()) + 1;
		boolean won = place == 1;
		Valley.change(player, l -> l.with("contest/read", at).with("contests", l.count("contests") + 1)
			.with("contestwins", l.count("contestwins") + (won ? 1 : 0)).with("cups/" + kind.id(), l.count("cups/" + kind.id()) + (won ? 1 : 0)));
		Component host = Component.translatable("guest.woodland." + kind.host.id());
		int thanks = THANKS[Math.min(place, THANKS.length) - 1];
		player.sendSystemMessage(Component.translatable("message.woodland.contest.result", host, mine, place, entries.size(), thanks), false);
		if (won) {
			Story.give(player, new ItemStack(Furniture.of(kind.cup).asItem()));
			player.sendSystemMessage(Component.translatable("message.woodland.contest.cup", host, Component.translatable(Furniture.of(kind.cup).getDescriptionId())), false);
		} else {
			Entry first = entries.getFirst();
			GuestKind best = Objects.requireNonNull(first.guest());
			Object[] said = new Object[2 + BEST];
			said[0] = Component.translatable("guest.woodland." + best.id());
			said[1] = first.score();
			for (int i = 0; i < BEST; i++) {
				said[2 + i] = Component.translatable("item.woodland." + first.caught().get(i).id());
			}
			player.sendSystemMessage(Component.translatable("message.woodland.contest.best", said), false);
		}
		Valley.pay(player, thanks);
		Errands.befriend(player, kind.host, 2);
		// read out on the evening itself, Patter strikes the drum once, as it said it would
		if (Almanac.day(player.level()) + 1 == at && GuestKind.PATTER.here(Valley.of(player.level()))) {
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), WoodlandSounds.RAIN_DRUM, SoundSource.NEUTRAL, 0.8F, 0.7F);
		}
	}

	/**
	 * Three neighbours who took part, each with three different catches of the season drawn by the day: honest
	 * catches, any of which somebody could have made that day in the parts of the valley open by then (what comes out only
	 * in the rain only if it rained), and so
	 * they can be beaten by looking for the rarer ones.
	 */
	private static List<Entry> rivals(final Ledger valley, final Kind kind, final Season season, final int at, final boolean wet) {
		List<Species> pool = Species.all().stream()
			.filter(s -> s.kind() == kind.caught && s.zone() != null && s.zone().ordinal() < Valley.parts(valley) && s.inSeason(season) && (wet || !s.rain())
				&& (Almanac.within(s.hours(), 10.0) || Almanac.within(s.hours(), 15.0)))
			.toList();
		Random random = new Random(at * 7919L + kind.ordinal() + 1L);
		List<Entry> rivals = new ArrayList<>();
		for (GuestKind guest : entrants(valley, kind, at)) {
			if (pool.size() < BEST) {
				break;
			}
			List<Species> drawn = new ArrayList<>(pool);
			List<Species> caught = new ArrayList<>();
			for (int i = 0; i < BEST; i++) {
				caught.add(drawn.remove(random.nextInt(drawn.size())));
			}
			caught.sort(Comparator.comparingInt(Species::price).reversed());
			rivals.add(new Entry(guest, caught.stream().mapToInt(Species::price).sum(), List.copyOf(caught)));
		}
		return rivals;
	}

	/**
	 * The three neighbours who take part on the given day (stored one late), drawn by the day; never the one keeping the
	 * notebook, nor Burr, who is in trade, nor Harmony, who keeps by the bell, nor Nightpost, who sleeps through the day.
	 */
	static List<GuestKind> entrants(final Ledger valley, final Kind kind, final int at) {
		List<GuestKind> guests = new ArrayList<>(List.of(GuestKind.values()));
		Collections.shuffle(guests, new Random(at * 7919L + kind.ordinal()));
		return guests.stream().filter(g -> g != kind.host && g != GuestKind.BURR && g != GuestKind.HARMONY && g != GuestKind.NIGHTPOST && g.here(valley)).limit(BEST).toList();
	}

	/**
	 * Where somebody spends the day while the notebook is open: the one keeping it stays at home, and those who take
	 * part stand round it on ground they can stand on, never in the water.
	 */
	static @Nullable BlockPos spot(final GuestKind guest, final Level level) {
		Kind kind = open(level);
		if (kind == null) {
			return null;
		}
		Ledger valley = Valley.of(level);
		BlockPos home = Rounds.home(kind.host, valley);
		if (guest == kind.host) {
			return home;
		}
		int place = entrants(valley, kind, Almanac.day(level) + 1).indexOf(guest);
		if (place < 0) {
			return null;
		}
		List<BlockPos> free = standable(level, home);
		return place < free.size() ? free.get(place) : home;
	}

	/** Dry ground with room to stand around a place, nearest first, in the chunks that are loaded. */
	static List<BlockPos> standable(final Level level, final BlockPos home) {
		List<BlockPos> free = new ArrayList<>();
		for (int[] step : AROUND) {
			BlockPos column = home.offset(step[0], 0, step[1]);
			if (!level.hasChunkAt(column)) {
				continue;
			}
			for (int y = 3; y >= -3; y--) {
				BlockPos at = column.above(y);
				if (clear(level, at) && clear(level, at.above()) && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) {
					free.add(at);
					break;
				}
			}
		}
		return free;
	}

	private static boolean clear(final Level level, final BlockPos at) {
		BlockState state = level.getBlockState(at);
		return state.getFluidState().isEmpty() && state.getCollisionShape(level, at).isEmpty();
	}
}
