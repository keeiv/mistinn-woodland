package life.shizune.woodland.test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.notebook.NotebookScreen;
import life.shizune.woodland.guest.Contest;
import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.time.Season;
import life.shizune.woodland.world.Places;
import life.shizune.woodland.world.Zone;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Waterside Day in summer: catches are written down by themselves, only the finest three different ones count, a fish
 * caught twice or a creature from the grass changes nothing, and at six the notebook is read out; the rarest three of
 * the season always win, and bring the reed cup home. Then both cups on a table, for the eye.
 */
public class WoodlandContestTest implements FabricClientGameTest {
	/** The fifth day of summer, at ten in the morning and half past six in the evening. */
	private static final long DAY = (Almanac.DAYS_IN_SEASON + Contest.DAY - 1) * (long) Almanac.DAY;
	private static final long MORNING = DAY + 4000L;
	private static final long EVENING = DAY + 12500L;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.on(p -> Valley.change(p.level().getServer(), l -> l.with("parts", Zone.values().length)));
			visit.command("time set " + MORNING);
			context.waitTicks(140);
			visit.on(p -> {
				ValleyVisit.check(Almanac.season(p.level()) == Season.SUMMER && Contest.open(p.level()) == Contest.Kind.FISH, "the fifth day of summer is Waterside Day");
				ValleyVisit.check(Valley.of(p).count("contest/told") == Almanac.day(p.level()) + 1, "and the morning says so");
				List<Species> fish = Species.all().stream().filter(s -> s.kind() == Species.Kind.FISH && s.zone() != null && s.inSeason(Season.SUMMER))
					.sorted(Comparator.comparingInt(Species::price)).toList();
				Species cheapest = fish.getFirst();
				Contest.caught(p, cheapest);
				ValleyVisit.check(Contest.score(p.level(), Valley.of(p)) == cheapest.price(), "one fish is written down");
				Contest.caught(p, cheapest);
				ValleyVisit.check(Contest.score(p.level(), Valley.of(p)) == cheapest.price(), "the same fish twice counts once");
				Species insect = Species.all().stream().filter(s -> s.kind() == Species.Kind.INSECT).findFirst().orElseThrow();
				Contest.caught(p, insect);
				ValleyVisit.check(Contest.score(p.level(), Valley.of(p)) == cheapest.price(), "a creature from the grass is not a fish");
				List<Species> rarest = fish.subList(fish.size() - 3, fish.size());
				rarest.forEach(s -> Contest.caught(p, s));
				int three = rarest.stream().mapToInt(Species::price).sum();
				ValleyVisit.check(Contest.score(p.level(), Valley.of(p)) == three, "only the finest three are added up");
				Contest.caught(p, fish.get(1));
				ValleyVisit.check(Contest.score(p.level(), Valley.of(p)) == three, "a lesser fish changes nothing");
			});
			visit.on(p -> ValleyVisit.check(fair(Valley.of(p.level())), "on a dry day nobody can beat the finest three that could be caught"));
			visit.on(p -> ValleyVisit.check(!Rounds.target(GuestKind.NIGHTPOST, p.level()).closerThan(Places.LANDING, 8.0), "the moth does not come down to the landing, as it sleeps by day"));
			visit.on(p -> Valley.change(p, l -> {
				Ledger known = l;
				for (GuestKind kind : GuestKind.values()) {
					known = known.with("friend/" + kind.id(), 12);
				}
				return known;
			}));
			context.waitTicks(10);
			context.setScreen(() -> new NotebookScreen(NotebookScreen.Tab.PEOPLE));
			context.waitTicks(10);
			visit.photo("contest_notebook");
			context.setScreen(() -> null);
			gather(context, visit, Places.LANDING, Contest.Kind.FISH, "three neighbours who take part come down to the landing, and Longreed stays");
			visit.photo("contest_landing");
			int chestnuts = visit.server(p -> Valley.of(p).count(Valley.CHESTNUTS));
			visit.command("time set " + EVENING);
			context.waitTicks(140);
			visit.on(p -> {
				ValleyVisit.check(Contest.open(p.level()) == null, "the notebook is closed at six");
				ValleyVisit.check(Valley.of(p).count("contests") == 1 && Valley.of(p).count("contest/read") == Valley.of(p).count("contest/at"), "it was read out once");
				ValleyVisit.check(Valley.of(p).count("contestwins") == 1 && Valley.of(p).count("cups/fish") == 1, "the rarest three of the season win");
				ValleyVisit.check(p.getInventory().hasAnyMatching(s -> s.is(Furniture.of("reed_cup").asItem())), "and the reed cup comes home");
				ValleyVisit.check(Valley.of(p).count(Valley.CHESTNUTS) == chestnuts + 500, "with chestnuts for thanks");
			});
			context.waitTicks(120);
			visit.on(p -> ValleyVisit.check(Valley.of(p).count("contests") == 1, "and only once"));
			visit.command("time set " + (DAY + 6000L));
			int y = visit.server(p -> {
				int x = -40;
				int z = 20;
				int ground = p.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z)).getY();
				for (BlockPos at : BlockPos.betweenClosed(x - 2, ground, z - 2, x + 3, ground + 4, z + 4)) {
					p.level().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
				}
				p.level().setBlockAndUpdate(new BlockPos(x, ground, z), Furniture.of("pale_table").defaultBlockState());
				p.level().setBlockAndUpdate(new BlockPos(x + 1, ground, z), Furniture.of("pale_table").defaultBlockState());
				p.level().setBlockAndUpdate(new BlockPos(x, ground + 1, z), Furniture.of("reed_cup").defaultBlockState());
				p.level().setBlockAndUpdate(new BlockPos(x + 1, ground + 1, z), Furniture.of("moth_cup").defaultBlockState());
				return ground;
			});
			visit.stand(-38.0, y + 0.6, 18.6, 30.0F, 24.0F);
			context.waitTicks(40);
			visit.photo("contest_cups");
			visit.command("time set " + ((Contest.DAY - 1) * (long) Almanac.DAY + 4000L));
			context.waitTicks(40);
			visit.on(p -> ValleyVisit.check(Contest.open(p.level()) == Contest.Kind.INSECT, "the fifth day of spring is Grass Day"));
			gather(context, visit, Places.GARDEN, Contest.Kind.INSECT, "and on Grass Day they come to the garden, and Frond stays");
			visit.photo("contest_garden");
			visit.on(p -> Contest.caught(p, Species.all().stream().filter(s -> s.kind() == Species.Kind.INSECT && s.zone() != null && s.inSeason(Season.SPRING))
				.min(Comparator.comparingInt(Species::price)).orElseThrow()));
			visit.command("time set " + ((Contest.DAY - 1) * (long) Almanac.DAY + 12500L));
			context.waitTicks(140);
			visit.on(p -> ValleyVisit.check(Valley.of(p).count("contests") == 2 && Valley.of(p).count("contestwins") == 1 && Valley.of(p).count("cups/insect") == 0,
				"one small creature does not win Grass Day, and the best three are read out"));
			visit.photo("contest_lost");
		}
	}

	/**
	 * Whether, over many days of every season without rain and however much of the valley is open, no neighbour's three
	 * come to more than the finest three that could be caught that day.
	 */
	private static boolean fair(final Ledger whole) {
		try {
			Method rivals = Contest.class.getDeclaredMethod("rivals", Ledger.class, Contest.Kind.class, Season.class, int.class, boolean.class);
			rivals.setAccessible(true);
			for (int parts = 1; parts <= Zone.values().length; parts++) {
				// as in Story, where the valley opens a part at a time
				Ledger valley = whole.without(Valley.FREE).with("parts", parts);
				int open = parts;
				for (Season season : Season.values()) {
					Contest.Kind kind = Contest.Kind.of(season);
					int finest = Species.all().stream().filter(s -> s.kind() == kind.caught && s.zone() != null && s.zone().ordinal() < open && s.inSeason(season)
							&& !s.rain() && (Almanac.within(s.hours(), 10.0) || Almanac.within(s.hours(), 15.0)))
						.map(Species::price).sorted(Comparator.reverseOrder()).limit(Contest.BEST).mapToInt(Integer::intValue).sum();
					for (int at = 1; at <= 300; at++) {
						for (Object entry : (List<?>) rivals.invoke(null, valley, kind, season, at, false)) {
							Method score = entry.getClass().getDeclaredMethod("score");
							score.setAccessible(true);
							if ((int) score.invoke(entry) > finest) {
								Woodland.LOGGER.info("[woodland test] unfair: parts {} {} day {} rival {} finest {}", parts, season, at, score.invoke(entry), finest);
								return false;
							}
						}
					}
				}
			}
			return true;
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	/** Waits until those who take part stand on their places round the one keeping the notebook, who is at home. */
	private static void gather(final ClientGameTestContext context, final ValleyVisit visit, final BlockPos home, final Contest.Kind kind, final String what) {
		visit.stand(home.getX() - 6.5, home.getY() + 1, home.getZ() - 7.5, -40.0F, 15.0F);
		boolean came = false;
		for (int i = 0; i < 75 && !came; i++) {
			context.waitTicks(40);
			came = visit.server(p -> {
				long there = Arrays.stream(GuestKind.values()).filter(g -> g != kind.host && Rounds.target(g, p.level()).closerThan(home, 8.0) && at(g, p)).count();
				return there == Contest.BEST && at(kind.host, p);
			});
		}
		visit.on(p -> Arrays.stream(GuestKind.values()).filter(g -> Rounds.find(g) != null).forEach(g -> Woodland.LOGGER.info("[woodland test] {} at {} for {}", g.id(),
			Rounds.find(g).blockPosition().toShortString(), Rounds.target(g, p.level()).toShortString())));
		ValleyVisit.check(came, what);
	}

	private static boolean at(final GuestKind kind, final ServerPlayer player) {
		GuestEntity guest = Rounds.find(kind);
		return guest != null && guest.position().distanceTo(Vec3.atBottomCenterOf(Rounds.target(kind, player.level()))) < 1.6;
	}
}
