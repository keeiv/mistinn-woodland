package life.shizune.woodland.test;

import java.util.List;
import life.shizune.woodland.garden.Hue;
import life.shizune.woodland.guest.Journal;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.Plants;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Zone;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The Valley Journal: on the last morning of a season Whorl's page comes; furniture and flowers of six colours put out
 * of doors are seen, the same furniture under a roof is not, and the first page of five bells brings a valley globe.
 */
public class WoodlandJournalTest implements FabricClientGameTest {
	/** The last day of spring, at eight in the morning. */
	private static final long LAST_DAY = (Almanac.DAYS_IN_SEASON - 1) * (long) Almanac.DAY + 2000L;
	private static final List<String> OUT = List.of("garden_bench", "paper_lamp", "rattan_chair", "pale_table", "mushroom_stool", "stepping_stone");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.on(p -> Valley.change(p.level().getServer(), l -> l.with("parts", Zone.values().length)));
			visit.stand(-30.5, 70, 50.5, 180.0F, 20.0F);
			context.waitTicks(40);
			double[] bare = visit.server(p -> Journal.look(p.level(), Valley.of(p.level())));
			visit.on(p -> {
				int row = 0;
				for (int x = -40; x < -20; x++) {
					for (int z = 44; z < 47; z++) {
						BlockPos top = p.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
						p.level().setBlockAndUpdate(top.below(), Blocks.GRASS_BLOCK.defaultBlockState());
						p.level().setBlockAndUpdate(top, z == 44 ? Furniture.of(OUT.get(row++ % OUT.size())).defaultBlockState()
							: Plants.flower(Hue.values()[Math.floorMod(x, 6) + (z == 46 ? 2 : 0)], Plants.KINDS.get(Math.floorMod(x, 3))).defaultBlockState());
					}
				}
			});
			context.waitTicks(10);
			visit.on(p -> {
				double[] now = Journal.look(p.level(), Valley.of(p.level()));
				ValleyVisit.check(now[0] >= 1.0 && now[0] > bare[0], "furniture out of doors is seen");
				ValleyVisit.check(now[1] >= 1.0 && now[2] >= 1.0, "and flowers, and their colours");
				BlockPos roof = p.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(-30, 0, 44)).above(2);
				for (int x = -40; x < -20; x++) {
					p.level().setBlockAndUpdate(new BlockPos(x, roof.getY(), 44), Blocks.SPRUCE_PLANKS.defaultBlockState());
				}
				double[] roofed = Journal.look(p.level(), Valley.of(p.level()));
				ValleyVisit.check(roofed[0] < now[0], "what is under a roof is nobody's business");
			});
			int near = visit.server(p -> Journal.bells(Journal.look(p.level(), Valley.of(p.level()))));
			int sight = context.computeOnClient(mc -> mc.options.renderDistance().get());
			context.runOnClient(mc -> mc.options.renderDistance().set(2));
			visit.on(p -> {
				BlockPos marsh = p.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(80, 0, 62));
				p.connection.teleport(marsh.getX() + 0.5, marsh.getY(), marsh.getZ() + 0.5, 0.0F, 0.0F);
			});
			context.waitTicks(300);
			visit.on(p -> ValleyVisit.check(p.level().getChunkSource().getChunkNow(-40 >> 4, 44 >> 4) == null, "from the marsh the garden bench is out of sight"));
			visit.command("time set " + LAST_DAY);
			context.waitTicks(300);
			context.runOnClient(mc -> mc.options.renderDistance().set(sight));
			visit.on(p -> {
				ValleyVisit.check(Valley.of(p.level()).count("journal/n") == 1, "the page is written on the last morning of the season");
				int bells = Valley.of(p.level()).count("journal/bells");
				ValleyVisit.check(bells == near, "and Whorl walks the whole valley, wherever anybody happens to be");
				ValleyVisit.check(bells >= 1 && bells <= 5 && Valley.of(p).count("journal/read") == 1 && Valley.of(p).count("journals") == 1, "and read");
			});
			visit.photo("journal_page");
			context.waitTicks(120);
			visit.on(p -> ValleyVisit.check(Valley.of(p.level()).count("journal/n") == 1, "once a season"));
			visit.on(p -> Valley.change(p.level().getServer(), l -> l.with("journal/n", 2).with("journal/bells", 5)));
			context.waitTicks(140);
			visit.on(p -> {
				ValleyVisit.check(Valley.of(p).has("journal/globe") && p.getInventory().hasAnyMatching(s -> s.is(Furniture.of("valley_globe").asItem())),
					"five bells bring a valley globe");
				ValleyVisit.check(Valley.of(p).count("journal/best") == 5, "and are remembered");
			});
			visit.photo("journal_five");
		}
	}
}
