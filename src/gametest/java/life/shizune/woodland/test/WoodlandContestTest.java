package life.shizune.woodland.test;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import life.shizune.woodland.client.notebook.NotebookScreen;
import life.shizune.woodland.guest.Contest;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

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
			visit.stand(Places.LANDING.getX() - 6.5, Places.LANDING.getY() + 1, Places.LANDING.getZ() - 7.5, -30.0F, 15.0F);
			context.waitTicks(500);
			visit.on(p -> ValleyVisit.check(Arrays.stream(GuestKind.values())
				.filter(g -> g != GuestKind.LONGREED && Rounds.target(g, p.level()).closerThan(Places.LANDING, 12.0)).count() == Contest.BEST,
				"three neighbours who take part spend the day at the landing"));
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
		}
	}
}
