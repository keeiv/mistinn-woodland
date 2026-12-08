package life.shizune.woodland.world;

import java.util.List;
import life.shizune.woodland.garden.Hue;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.Plants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/** The plans of what the valley builds together. */
public final class Works {
	/** The warm water of the footbath. */
	public static final AABB WARM = new AABB(-26, 64, -44, -21, 67, -40);
	/** The top of the lookout, from where the stars seem closer. */
	public static final BlockPos TOP = new BlockPos(-56, 74, 0);

	public static final Blueprint BRIDGE = bridge();
	public static final Blueprint LAMPS = lamps();
	public static final Blueprint BOWER = bower();
	public static final Blueprint WELL = well();
	public static final Blueprint GREENHOUSE = greenhouse();
	public static final Blueprint LOOKOUT = lookout();
	public static final Blueprint FOOTBATH = footbath();
	public static final Blueprint WINDMILL = windmill();
	public static final Blueprint GATE = gate();
	public static final Blueprint PIER = pier();

	private Works() {
	}

	private static Blueprint bridge() {
		Blueprint b = new Blueprint();
		int water = ValleyShape.WATER;
		for (int x = 39; x <= 56; x++) {
			// a low arch over the stream, whose middle runs near x 48 here
			int y = water + 1 + (Math.abs(x - 48) <= 3 ? 1 : 0);
			for (int z = -5; z <= -3; z++) {
				if (ValleyShape.ground(x, z) < y) {
					b.set(x, y, z, Blocks.SPRUCE_PLANKS);
				}
			}
			for (int z : new int[] {-6, -2}) {
				if (ValleyShape.ground(x, z) < y) {
					b.set(x, y, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
					b.set(x, y + 1, z, Blocks.SPRUCE_FENCE);
				}
			}
		}
		b.set(45, water + 4, -6, Blocks.LANTERN).set(51, water + 4, -2, Blocks.LANTERN);
		return b.done();
	}

	private static Blueprint lamps() {
		Blueprint b = new Blueprint();
		int[][] spots = {{3, 14}, {-3, 20}, {-7, -2}, {9, -4}, {18, -4}, {27, -6}, {-9, 7}, {-22, 17}, {-29, 24}, {-9, -20}, {-12, -32}, {4, 34}, {5, 48}, {36, 3}};
		for (int[] spot : spots) {
			int y = Math.max(ValleyShape.ground(spot[0], spot[1]), ValleyShape.WATER);
			b.set(spot[0], y + 1, spot[1], Blocks.MOSSY_COBBLESTONE_WALL);
			b.set(spot[0], y + 2, spot[1], Blocks.SPRUCE_FENCE);
			b.set(spot[0], y + 3, spot[1], Furniture.of("moss_lantern"));
		}
		return b.done();
	}

	private static Blueprint bower() {
		Blueprint b = new Blueprint();
		int y = ValleyShape.GROUND;
		for (int x : new int[] {-4, 4}) {
			b.box(x, y + 1, 12, x, y + 4, 12, Blocks.STRIPPED_OAK_LOG);
		}
		for (int x = -5; x <= 5; x++) {
			b.set(x, y + 5, 12, Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
			if (x % 2 != 0) {
				b.set(x, y + 4, 12, Furniture.of("wind_chime"));
			}
			b.set(x, y + 6, 12, Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
		}
		return b.done();
	}

	private static BlockState hanging(final Block lantern) {
		return lantern.defaultBlockState().setValue(LanternBlock.HANGING, true);
	}

	private static BlockState stair(final Block block, final Direction facing) {
		return block.defaultBlockState().setValue(StairBlock.FACING, facing);
	}

	/** A round stone well with a little roof, south of the fire. */
	private static Blueprint well() {
		Blueprint b = new Blueprint();
		int y = ValleyShape.GROUND;
		b.box(6, y + 1, 16, 8, y + 5, 18, Blocks.AIR);
		b.box(6, y, 16, 8, y, 18, Blocks.COBBLESTONE);
		b.box(6, y + 1, 16, 8, y + 1, 18, Blocks.MOSSY_COBBLESTONE);
		b.set(6, y + 1, 18, Blocks.COBBLESTONE).set(8, y + 1, 17, Blocks.COBBLESTONE);
		b.set(7, y - 1, 17, Blocks.COBBLESTONE).set(7, y, 17, Blocks.WATER).set(7, y + 1, 17, Blocks.AIR);
		b.box(6, y + 2, 17, 6, y + 3, 17, Blocks.SPRUCE_FENCE);
		b.box(8, y + 2, 17, 8, y + 3, 17, Blocks.SPRUCE_FENCE);
		for (int x = 5; x <= 9; x++) {
			b.set(x, y + 4, 16, stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH)).set(x, y + 4, 18, stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
			b.set(x, y + 4, 17, Blocks.DARK_OAK_PLANKS).set(x, y + 5, 17, Blocks.DARK_OAK_SLAB);
		}
		b.set(7, y + 3, 17, hanging(Blocks.LANTERN));
		return b.done();
	}

	/** A glass house for the flowers, north of the garden. */
	private static Blueprint greenhouse() {
		Blueprint b = new Blueprint();
		int f = 65;
		b.plot(-47, -10, -39, -1, f, 8);
		for (int x = -46; x <= -40; x++) {
			for (int z = -9; z <= -2; z++) {
				boolean wall = x == -46 || x == -40 || z == -9 || z == -2;
				boolean post = (x == -46 || x == -43 || x == -40) && (z == -9 || z == -2) || (x == -46 || x == -40) && z == -5;
				if (wall) {
					b.set(x, f, z, Blocks.MOSSY_STONE_BRICKS).set(x, f + 1, z, post ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.STONE_BRICKS);
					b.box(x, f + 2, z, x, f + 3, z, post ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.GLASS);
				} else {
					b.set(x, f, z, x == -43 ? Blocks.GRAVEL : Blocks.GRASS_BLOCK);
				}
			}
		}
		// the roof steps in towards a ridge
		for (int step = 0; step <= 3; step++) {
			for (int z = -9; z <= -2; z++) {
				Block pane = z == -9 || z == -2 || step == 3 ? Blocks.DARK_OAK_PLANKS : Blocks.GLASS;
				b.set(-46 + step, f + 4 + step, z, pane).set(-40 - step, f + 4 + step, z, pane);
			}
			for (int z : new int[] {-9, -2}) {
				for (int x = -45 + step; x <= -41 - step; x++) {
					b.set(x, f + 4 + step, z, Blocks.GLASS);
				}
			}
		}
		b.set(-43, f + 1, -2, Blocks.AIR).set(-43, f + 2, -2, Blocks.AIR).set(-43, f, -2, Blocks.GRAVEL).set(-43, f + 3, -2, Blocks.DARK_OAK_PLANKS);
		b.set(-43, f, -1, Blocks.GRAVEL);
		for (int z = -8; z <= -3; z++) {
			for (int x : new int[] {-45, -44, -42, -41}) {
				if ((x + z) % 2 == 0) {
					b.set(x, f + 1, z, Plants.flower(Hue.values()[Math.floorMod(x * 3 + z, 3)], List.of("chimebell", "wickflower", "mistthistle").get(Math.floorMod(z, 3))));
				}
			}
		}
		b.set(-43, f + 6, -5, hanging(Blocks.LANTERN)).set(-43, f + 1, -8, Blocks.COMPOSTER);
		return b.done();
	}

	/** A wooden tower on the meadow's highest ground, with something to see the stars by. */
	private static Blueprint lookout() {
		Blueprint b = new Blueprint();
		int top = TOP.getY() - 1;
		for (int x = -58; x <= -54; x += 4) {
			for (int z = -2; z <= 2; z += 4) {
				b.box(x, ValleyShape.ground(x, z), z, x, top, z, Blocks.STRIPPED_SPRUCE_LOG);
			}
		}
		b.box(-58, top, -2, -54, top, 2, Blocks.SPRUCE_PLANKS);
		b.box(-57, 70, -2, -55, 70, -2, Blocks.SPRUCE_FENCE).box(-57, 70, 2, -55, 70, 2, Blocks.SPRUCE_FENCE);
		for (int x = -58; x <= -54; x++) {
			b.set(x, top + 1, -2, Blocks.SPRUCE_FENCE).set(x, top + 1, 2, Blocks.SPRUCE_FENCE);
			b.set(-58, top + 1, x + 56, Blocks.SPRUCE_FENCE).set(-54, top + 1, x + 56, Blocks.SPRUCE_FENCE);
		}
		// the way up, along a post of its own
		int foot = ValleyShape.ground(-54, 0);
		b.box(-54, foot + 1, 0, -54, top, 0, Blocks.STRIPPED_SPRUCE_LOG);
		for (int y = ValleyShape.ground(-55, 0) + 1; y <= top; y++) {
			b.set(-55, y, 0, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
		}
		b.set(-57, top + 1, -1, Furniture.of("telescope")).set(-57, top + 1, 1, Furniture.of("bark_stool")).set(-55, top + 1, -1, Furniture.of("reed_mat"));
		b.set(-58, top + 2, -2, Furniture.of("moss_lantern")).set(-54, top + 2, 2, Furniture.of("moss_lantern"));
		return b.done();
	}

	/** Warm water to put the feet in, among the pines. */
	private static Blueprint footbath() {
		Blueprint b = new Blueprint();
		int f = 65;
		b.plot(-29, -47, -19, -38, f, 7);
		b.box(-27, f - 1, -45, -21, f - 1, -40, Blocks.SMOOTH_STONE);
		b.box(-27, f, -45, -21, f, -40, Blocks.MOSSY_STONE_BRICKS);
		b.box(-26, f, -44, -22, f, -41, Blocks.WATER);
		b.set(-27, f, -43, Blocks.STONE_BRICKS).set(-21, f, -41, Blocks.STONE_BRICKS).set(-24, f, -45, Blocks.STONE_BRICKS);
		for (int x : new int[] {-28, -20}) {
			for (int z : new int[] {-46, -39}) {
				b.box(x, f + 1, z, x, f + 3, z, Blocks.STRIPPED_SPRUCE_LOG);
			}
		}
		b.box(-29, f + 4, -47, -19, f + 4, -38, Blocks.SPRUCE_SLAB);
		b.box(-27, f + 4, -45, -21, f + 4, -40, Blocks.AIR);
		b.box(-27, f + 5, -45, -21, f + 5, -40, Blocks.DARK_OAK_SLAB).box(-26, f + 5, -44, -22, f + 5, -41, Blocks.AIR);
		for (int x = -26; x <= -22; x += 2) {
			b.set(x, f + 1, -46, Furniture.of("bark_stool"));
		}
		b.set(-28, f + 1, -42, Furniture.of("garden_bench").defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
		b.set(-24, f + 3, -46, hanging(Blocks.LANTERN)).set(-24, f + 3, -39, hanging(Blocks.LANTERN));
		return b.done();
	}

	/** A small mill whose sails caught the wind once and kept it. */
	private static Blueprint windmill() {
		Blueprint b = new Blueprint();
		int f = 66;
		b.plot(8, 56, 20, 69, f, 16);
		for (int y = f + 1; y <= f + 9; y++) {
			int in = y > f + 4 ? 1 : 0;
			for (int x = 11 + in; x <= 17 - in; x++) {
				for (int z = 61 + in; z <= 67 - in; z++) {
					boolean edgeX = x == 11 + in || x == 17 - in;
					boolean edgeZ = z == 61 + in || z == 67 - in;
					if (edgeX && edgeZ) {
						b.set(x, y, z, in == 0 ? Blocks.AIR : Blocks.STRIPPED_DARK_OAK_LOG);
					} else if (edgeX || edgeZ) {
						b.set(x, y, z, y <= f + 2 ? Blocks.MOSSY_COBBLESTONE : y <= f + 4 ? Blocks.COBBLESTONE : Blocks.STRIPPED_OAK_WOOD);
					}
				}
			}
		}
		b.box(12, f, 62, 16, f, 66, Blocks.SPRUCE_PLANKS).box(12, f + 5, 62, 16, f + 5, 66, Blocks.SPRUCE_PLANKS);
		for (int step = 0; step < 4; step++) {
			b.box(11 + step, f + 10 + step, 61 + step, 17 - step, f + 10 + step, 67 - step, Blocks.DARK_OAK_PLANKS);
		}
		b.box(11, f + 1, 64, 11, f + 2, 64, Blocks.AIR);
		b.set(14, f + 7, 66, Blocks.GLASS).set(16, f + 7, 64, Blocks.GLASS).set(14, f + 2, 67, Blocks.GLASS);
		b.set(14, f + 4, 64, hanging(Blocks.LANTERN)).set(15, f + 1, 65, Blocks.GRINDSTONE.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
		b.set(13, f + 1, 66, Blocks.HAY_BLOCK).set(12, f + 1, 66, Blocks.HAY_BLOCK).set(12, f + 2, 66, Blocks.HAY_BLOCK).set(15, f + 1, 62, Blocks.BARREL);
		// the sails, on the side that looks towards the clearing
		b.set(14, f + 8, 61, Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
		b.set(14, f + 8, 60, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
		for (int i = 1; i <= 5; i++) {
			int[][] arms = {{i, i, 0, 1}, {-i, -i, 0, -1}, {-i, i, -1, 0}, {i, -i, 1, 0}};
			for (int[] arm : arms) {
				b.set(14 + arm[0], f + 8 + arm[1], 60, Blocks.SPRUCE_FENCE);
				if (i > 1) {
					b.set(14 + arm[0] + arm[2], f + 8 + arm[1] + arm[3], 60, Blocks.WOOL.white());
				}
			}
		}
		return b.done();
	}

	/** A gate over the way in from the south, with a lamp on each side. */
	private static Blueprint gate() {
		Blueprint b = new Blueprint();
		for (int x : new int[] {-1, 6}) {
			int y = ValleyShape.ground(x, 28);
			b.set(x, y + 1, 28, Blocks.MOSSY_STONE_BRICKS);
			b.box(x, y + 2, 28, x, 70, 28, Blocks.STRIPPED_DARK_OAK_LOG);
		}
		b.box(-1, 69, 28, 6, 69, 28, Blocks.DARK_OAK_FENCE);
		for (int x = -3; x <= 8; x++) {
			b.set(x, 71, 28, Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
			b.set(x, 72, 28, Math.abs(x * 2 - 5) > 8 ? Blocks.MOSS_CARPET : Blocks.DARK_OAK_SLAB);
		}
		b.set(0, 68, 28, hanging(Blocks.LANTERN)).set(5, 68, 28, hanging(Blocks.LANTERN)).set(2, 68, 28, Furniture.of("wind_chime")).set(3, 68, 28, Furniture.of("wind_chime"));
		b.set(-2, 70, 28, hanging(Blocks.LANTERN)).set(7, 70, 28, hanging(Blocks.LANTERN));
		return b.done();
	}

	/** A long boardwalk out over the marsh, with a roof at its end. */
	private static Blueprint pier() {
		Blueprint b = new Blueprint();
		int y = ValleyShape.WATER + 1;
		b.box(58, y + 1, 64, 82, y + 3, 68, Blocks.AIR);
		b.box(58, y, 65, 78, y, 67, Blocks.SPRUCE_PLANKS);
		for (int x = 61; x <= 77; x += 4) {
			int z = x % 8 == 5 ? 64 : 68;
			b.box(x, ValleyShape.ground(x, z) + 1, z, x, y + 1, z, Blocks.SPRUCE_FENCE);
			b.set(x, y + 2, z, Blocks.LANTERN);
		}
		b.box(78, y, 63, 84, y, 69, Blocks.SPRUCE_PLANKS);
		for (int x : new int[] {78, 84}) {
			for (int z : new int[] {63, 69}) {
				b.box(x, ValleyShape.ground(x, z) + 1, z, x, y - 1, z, Blocks.SPRUCE_LOG).box(x, y, z, x, y + 3, z, Blocks.STRIPPED_SPRUCE_LOG);
			}
		}
		for (int step = 0; step <= 3; step++) {
			b.box(77 + step, y + 4 + step, 62 + step, 85 - step, y + 4 + step, 70 - step, step == 3 ? Blocks.MOSS_BLOCK : Blocks.DARK_OAK_PLANKS);
			if (step < 3) {
				b.box(78 + step, y + 4 + step, 63 + step, 84 - step, y + 4 + step, 69 - step, Blocks.AIR);
			}
		}
		b.set(81, y + 6, 66, hanging(Blocks.LANTERN));
		b.set(83, y + 1, 64, Furniture.of("bark_stool")).set(83, y + 1, 66, Furniture.of("bark_stool")).set(83, y + 1, 68, Furniture.of("bark_stool"));
		b.set(79, y + 1, 64, Blocks.BARREL).set(80, y + 1, 68, Furniture.of("stump_table"));
		return b.done();
	}
}
