package life.shizune.woodland.test;

import java.util.List;
import java.util.function.Predicate;
import life.shizune.woodland.home.HomeBlock;
import life.shizune.woodland.home.LampBlock;
import life.shizune.woodland.home.Paint;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.FogEdge;
import life.shizune.woodland.world.Isles;
import life.shizune.woodland.world.ValleyShape;
import life.shizune.woodland.world.Zone;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Pictures of the valley under a shader pack (-Pshaders, with the pack put in the run folder by hand): the fog at the
 * edge of the valley at two render distances, the ridge at the end of the map, the hours of a day, lamps and painted
 * furniture at night, rooms lit at night, an isle by day and night, and a valley before its bell has rung. Nothing is checked beyond the scenes being set:
 * the pictures are there to be looked at and measured.
 */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandShadeTest implements FabricClientGameTest {
	private static final List<String> LAMPS = List.of("paper_lamp", "lamp_post", "stone_lantern", "mushroom_lamp", "candle_dish", "star_lamp");
	private static final List<String> PAINTED = List.of("rattan_chair", "garden_bench", "mushroom_stool");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass()) || !Boolean.getBoolean("woodland.shaders")) {
			return;
		}
		context.getInput().resizeWindow(1280, 720);
		try {
			try (ValleyVisit visit = new ValleyVisit(context, false)) {
				visit.command("gamerule advance_time false");
				visit.command("time set 3500");
				context.waitTicks(200);
				visit.photo("shade_silent");
			}
			try (ValleyVisit visit = new ValleyVisit(context, true)) {
				visit.command("gamerule advance_time false");
				visit.command("gamerule advance_weather false");
				visit.command("gamerule send_command_feedback false");
				visit.command("time set 4000");
				visit.command("gamemode survival @a");
				context.runOnClient(mc -> mc.gui.hud.toggle());
				this.edge(context, visit);
				this.ridge(context, visit);
				visit.on(p -> Valley.change(p.level().getServer(), l -> l.with("parts", Zone.values().length)));
				visit.command("gamemode spectator @a");
				this.hours(context, visit);
				this.lamps(context, visit);
				this.rooms(context, visit);
				visit.command("gamemode survival @a");
				this.isle(context, visit);
				context.runOnClient(mc -> mc.gui.hud.toggle());
			}
		} finally {
			context.getInput().resizeWindow(854, 480);
		}
	}

	/** Just inside the first part of the valley, out under the open sky, looking out into the fog. */
	private void edge(final ClientGameTestContext context, final ValleyVisit visit) {
		double[] spot = visit.server(p -> clear(p, x -> Zone.outside(x[0], x[1], 1) > -9.0 && Zone.outside(x[0], x[1], 1) < -3.0));
		for (int distance : new int[] {12, 6}) {
			context.runOnClient(mc -> mc.options.renderDistance().set(distance));
			visit.stand(spot[0], spot[2], spot[1], -90.0F, 2.0F);
			context.waitTicks(260);
			visit.photo("shade_edge_r" + distance);
		}
		context.runOnClient(mc -> mc.options.renderDistance().set(12));
	}

	/** Somebody free to fly, near the ridge at the end of the map. */
	private void ridge(final ClientGameTestContext context, final ValleyVisit visit) {
		double[] spot = visit.server(p -> clear(p, x -> FogEdge.beyond(p, x[0], x[1]) > -16.0 && FogEdge.beyond(p, x[0], x[1]) < -6.0));
		// from above the trees, as somebody flying in creative sees it
		visit.command("gamemode spectator @a");
		visit.stand(spot[0], spot[2] + 14.0, spot[1], -90.0F, 12.0F);
		context.waitTicks(200);
		visit.photo("shade_ridge");
	}

	/** The first spot walking east along a few lines where the test holds and the sky is open round it and ahead. */
	private static double[] clear(final ServerPlayer player, final Predicate<double[]> near) {
		for (double z : new double[] {0.5, 20.5, -20.5, 40.5, -40.5, 60.5}) {
			for (double x = 0.5; x < 2000.0; x += 1.0) {
				if (near.test(new double[] {x, z}) && open(player, (int) Math.floor(x), (int) Math.floor(z))) {
					return new double[] {x, z, ground(player, x, z)};
				}
			}
		}
		return new double[] {0.5, 0.5, ground(player, 0.5, 0.5)};
	}

	private static boolean open(final ServerPlayer player, final int x, final int z) {
		for (int ahead = -2; ahead <= 6; ahead++) {
			for (int side = -2; side <= 2; side++) {
				BlockPos at = new BlockPos(x + ahead, 0, z + side);
				BlockPos top = player.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
				if (player.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, at).getY() != top.getY() || !player.level().getFluidState(top.below()).isEmpty()) {
					return false;
				}
			}
		}
		return true;
	}

	/** An isle by day and by night. */
	private void isle(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.command("time set 6000");
		visit.on(p -> Isles.SITE.rebuild(p.level(), 0, 1));
		visit.stand(17.5, 64.0, 11.5, 180.0F, 0.0F);
		context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("sail", "new", 1)));
		context.waitTicks(50);
		context.waitFor(mc -> mc.gui.screen() == null && mc.level != null, 400);
		context.waitTicks(80);
		visit.photo("shade_isle");
		visit.command("time set 18000");
		context.waitTicks(40);
		visit.photo("shade_isle_night");
	}

	/** The same view at five hours. */
	private void hours(final ClientGameTestContext context, final ValleyVisit visit) {
		int[] times = {23200, 2000, 6000, 11800, 12800, 18000};
		String[] names = {"dawn", "morning", "noon", "evening", "dusk", "night"};
		for (int i = 0; i < times.length; i++) {
			visit.command("time set " + times[i]);
			visit.stand(-2.5, ValleyShape.GROUND + 2.2, 13.5, 188.0F, 0.0F);
			context.waitTicks(40);
			visit.photo("shade_" + names[i]);
			visit.stand(54.5, ValleyShape.GROUND + 5.0, -22.5, 190.0F, 8.0F);
			context.waitTicks(20);
			visit.photo("shade_" + names[i] + "_far");
		}
	}

	/** A row of lit lamps and painted furniture on the grass at night, and the same row by day. */
	private void lamps(final ClientGameTestContext context, final ValleyVisit visit) {
		double y = visit.server(p -> {
			int x = 6;
			int z = 30;
			double ground = ground(p, x, z);
			for (int i = 0; i < LAMPS.size(); i++) {
				BlockPos at = BlockPos.containing(x + i * 2 - 5, ground, z);
				p.level().setBlockAndUpdate(at, lit(Furniture.of(LAMPS.get(i))));
			}
			Paint[] paints = {Paint.RED, Paint.BLUE, Paint.YELLOW};
			for (int i = 0; i < PAINTED.size(); i++) {
				BlockPos at = BlockPos.containing(x + i * 3 - 3, ground, z - 3);
				p.level().setBlockAndUpdate(at, Furniture.of(PAINTED.get(i)).defaultBlockState().trySetValue(HomeBlock.PAINT, paints[i]));
			}
			p.level().setBlockAndUpdate(BlockPos.containing(x + 5, ground, z - 3), Furniture.of("tea_stove").defaultBlockState());
			// a lantern held up by nothing, as the one that drifts in over the fog is drawn
			Display.BlockDisplay lantern = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, p.level());
			lantern.setBlockState(lit(Furniture.of("paper_lamp")));
			lantern.setBrightnessOverride(new Brightness(15, 15));
			lantern.setPos(x + 2.5, ground + 2.0, z - 6.5);
			p.level().addFreshEntity(lantern);
			return ground;
		});
		for (int time : new int[] {18000, 13000, 6000}) {
			visit.command("time set " + time);
			visit.stand(6.5, y + 1.0, 21.5, 0.0F, 14.0F);
			context.waitTicks(40);
			visit.photo("shade_lamps_" + time);
		}
	}

	/**
	 * Two rooms at night, as somebody furnishes them: one with a paper wall and every lamp not yet seen, and one with a
	 * single lamp in a corner, so that the light can be seen falling away across a room.
	 */
	private void rooms(final ClientGameTestContext context, final ValleyVisit visit) {
		int x = -40;
		int z = -30;
		int y = visit.server(p -> {
			int ground = (int) ground(p, x + 3, z + 3);
			for (int room = 0; room < 2; room++) {
				int left = x + room * 10;
				for (BlockPos at : BlockPos.betweenClosed(left, ground - 1, z, left + 6, ground + 4, z + 6)) {
					boolean edge = at.getX() == left || at.getX() == left + 6 || at.getZ() == z || at.getZ() == z + 6 || at.getY() == ground - 1 || at.getY() == ground + 4;
					p.level().setBlockAndUpdate(at, edge ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
				}
			}
			for (int up = 0; up < 3; up++) {
				for (int along = 1; along < 6; along++) {
					p.level().setBlockAndUpdate(new BlockPos(x + along, ground + up, z + 6), Furniture.of(up == 0 ? "paper_wall_foot" : up == 2 ? "paper_wall_head"
						: "paper_wall").defaultBlockState());
				}
			}
			List<String> lamps = List.of("moss_lantern", "star_globe", "pumpkin_lamp", "sea_glass_lamp", "shell_lamp", "isle_lantern", "shadow_lamp");
			for (int i = 0; i < lamps.size(); i++) {
				p.level().setBlockAndUpdate(new BlockPos(x + 1 + i % 5, ground, z + 1 + i / 5 * 3), lit(Furniture.of(lamps.get(i))));
			}
			p.level().setBlockAndUpdate(new BlockPos(x + 3, ground + 3, z + 3), lit(Furniture.of("star_mobile")));
			p.level().setBlockAndUpdate(new BlockPos(x + 5, ground + 1, z), Furniture.of("sea_glass_pane").defaultBlockState());
			p.level().setBlockAndUpdate(new BlockPos(x + 11, ground, z + 1), lit(Furniture.of("candle_dish")));
			p.level().setBlockAndUpdate(new BlockPos(x + 14, ground, z + 4), Furniture.of("rattan_chair").defaultBlockState().trySetValue(HomeBlock.PAINT, Paint.PINK));
			return ground;
		});
		visit.command("time set 18000");
		visit.stand(x + 3.5, y, z + 1.5, 0.0F, 10.0F);
		context.waitTicks(40);
		visit.photo("shade_room_paper");
		visit.stand(x + 3.5, y, z + 4.5, 180.0F, 10.0F);
		context.waitTicks(20);
		visit.photo("shade_room_lamps");
		visit.stand(x + 15.5, y, z + 5.5, 135.0F, 12.0F);
		context.waitTicks(20);
		visit.photo("shade_room_one_lamp");
	}

	private static BlockState lit(final Block block) {
		return block.defaultBlockState().trySetValue(LampBlock.LIT, true);
	}

	private static double ground(final ServerPlayer player, final double x, final double z) {
		return player.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, 0, z)).getY();
	}
}
