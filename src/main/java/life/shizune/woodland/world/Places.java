package life.shizune.woodland.world;

import life.shizune.woodland.registry.WoodlandBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

/** The valley's built places: where each stands, and how it is put together. */
public final class Places {
	private static final int G = ValleyShape.GROUND;

	/** The bell, hanging from the bent tree. */
	public static final BlockPos BELL = new BlockPos(0, G + 3, -9);
	/** The fire the night tea is held at. */
	public static final BlockPos FIRE = new BlockPos(0, G + 1, 6);
	/** The desk in the House of Names. */
	public static final BlockPos DESK = new BlockPos(-19, G + 2, -10);
	/** Where somebody new to the valley stands. */
	public static final BlockPos ARRIVAL = new BlockPos(4, G + 1, 25);
	/** Before the door of the traveller's own cottage. */
	public static final BlockPos COTTAGE = new BlockPos(17, G + 1, -8);
	public static final BlockPos STALL = new BlockPos(-15, G + 1, 12);
	public static final BlockPos WORKSHOP = new BlockPos(33, ground(33, -15) + 1, -11);
	public static final BlockPos LANDING = new BlockPos(41, ValleyShape.WATER + 2, 10);
	public static final BlockPos GARDEN = new BlockPos(-46, ground(-46, 14) + 1, 18);
	public static final BlockPos TEAHOUSE = new BlockPos(-34, ground(-34, 34) + 1, 30);
	public static final BlockPos POST = new BlockPos(-14, ground(-14, -50) + 1, -47);
	public static final BlockPos STAGE = new BlockPos(6, ValleyShape.WATER + 2, 74);

	private Places() {
	}

	private static int ground(final int x, final int z) {
		return Math.max(ValleyShape.ground(x, z), ValleyShape.WATER + 1);
	}

	static Blueprint valley() {
		Blueprint b = new Blueprint();
		path(b, 0, 22, 0, -5);
		path(b, 0, 2, -15, -4);
		path(b, 0, 2, 17, -8);
		path(b, 0, 8, -13, 10);
		path(b, 6, 0, 33, -10);
		path(b, 33, -10, 40, 10);
		path(b, -15, 10, -33, 29);
		path(b, -33, 29, -46, 19);
		path(b, -8, -8, -14, -46);
		path(b, 2, 22, 5, 73);
		bellTree(b);
		fire(b);
		houseOfNames(b);
		cottage(b);
		stall(b);
		workshop(b);
		landing(b);
		garden(b);
		teahouse(b);
		post(b);
		stage(b);
		Growth.scatter(b);
		return b.done();
	}

	/** A trodden way, broken up where the grass has grown back. */
	private static void path(final Blueprint b, final int x0, final int z0, final int x1, final int z1) {
		double length = Math.hypot(x1 - x0, z1 - z0);
		for (double d = 0; d <= length; d += 0.4) {
			double t = d / length;
			double sway = 1.6 * Math.sin(d * 0.21) * Math.sin(Math.PI * t);
			double cx = x0 + (x1 - x0) * t - (z1 - z0) / length * sway;
			double cz = z0 + (z1 - z0) * t + (x1 - x0) / length * sway;
			for (int x = (int) Math.round(cx - 0.8); x <= Math.round(cx + 0.8); x++) {
				for (int z = (int) Math.round(cz - 0.8); z <= Math.round(cz + 0.8); z++) {
					int y = ValleyShape.ground(x, z);
					double worn = ValleyShape.noise(x * 0.63 + 3.0, z * 0.63);
					if (y > ValleyShape.WATER && worn > -0.45) {
						b.set(x, y, z, worn > 0.55 ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH);
						b.set(x, y + 1, z, Blocks.AIR);
						b.set(x, y + 2, z, Blocks.AIR);
					}
				}
			}
		}
	}

	private static BlockState leaves(final Block block) {
		return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	}

	private static BlockState log(final Block block, final Direction.Axis axis) {
		return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
	}

	private static BlockState stair(final Block block, final Direction facing) {
		return block.defaultBlockState().setValue(StairBlock.FACING, facing);
	}

	private static BlockState hanging() {
		return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
	}

	/** The old tree that bends over the clearing, with the bell under its long branch. */
	private static void bellTree(final Blueprint b) {
		// the trunk leans away, thinks better of it, and comes back over the clearing as one long branch
		int[] bole = {9, 9, 10, 10, 10, 9, 8, 7};
		for (int i = 0; i < bole.length; i++) {
			b.box(bole[i], G + 1 + i, -10, bole[i] + 1, G + 1 + i, -9, Blocks.DARK_OAK_WOOD);
		}
		int[][] roots = {{8, -10}, {8, -8}, {11, -9}, {12, -10}, {10, -11}, {9, -12}, {10, -8}, {11, -7}, {7, -9}};
		for (int[] root : roots) {
			b.set(root[0], G + 1, root[1], Blocks.DARK_OAK_WOOD);
		}
		b.box(3, G + 9, -9, 7, G + 9, -9, Blocks.DARK_OAK_WOOD);
		b.box(-2, G + 8, -9, 3, G + 8, -9, Blocks.DARK_OAK_WOOD);
		b.set(-3, G + 9, -9, Blocks.DARK_OAK_WOOD).set(-4, G + 9, -10, Blocks.DARK_OAK_WOOD);
		b.box(9, G + 9, -10, 10, G + 11, -10, Blocks.DARK_OAK_WOOD);
		crown(b, 9, G + 13, -10, 5.8, 2.6);
		crown(b, 4, G + 11, -11, 3.6, 1.8);
		crown(b, -4, G + 10, -10, 3.0, 1.6);
		for (int y = G + 4; y <= G + 7; y++) {
			b.set(0, y, -9, Blocks.IRON_CHAIN);
		}
		b.set(BELL.getX(), BELL.getY(), BELL.getZ(), WoodlandBlocks.VERDIGRIS_BELL);
		// two small lanterns, as the old keeper left them
		b.set(5, G + 8, -9, Blocks.IRON_CHAIN).set(5, G + 7, -9, hanging()).set(-2, G + 7, -9, hanging());
		b.box(-1, G, -10, 1, G, -8, Blocks.MOSSY_COBBLESTONE);
		b.set(0, G, -9, Blocks.CHISELED_STONE_BRICKS);
	}

	private static void crown(final Blueprint b, final int cx, final int cy, final int cz, final double wide, final double high) {
		for (int x = (int) -wide; x <= wide; x++) {
			for (int y = (int) -high; y <= high; y++) {
				for (int z = (int) -wide; z <= wide; z++) {
					double far = (x * x + z * z) / (wide * wide) + y * y / (high * high);
					double edge = 0.86 + 0.28 * ValleyShape.noise((cx + x) * 0.7 + y * 3.1, (cz + z) * 0.7 + y * 1.7);
					BlockPos pos = new BlockPos(cx + x, cy + y, cz + z);
					if (far < edge && !b.blocks().containsKey(pos)) {
						b.set(pos.getX(), pos.getY(), pos.getZ(), leaves((x + y * 2 + z) % 5 == 0 ? Blocks.AZALEA_LEAVES : Blocks.DARK_OAK_LEAVES));
					}
				}
			}
		}
	}

	private static void fire(final Blueprint b) {
		int x = FIRE.getX();
		int z = FIRE.getZ();
		// short grass round the fire: somebody sits here every evening
		for (int dx = -6; dx <= 6; dx++) {
			for (int dz = -6; dz <= 6; dz++) {
				if (dx * dx + dz * dz < 40) {
					b.box(x + dx, G + 1, z + dz, x + dx, G + 2, z + dz, Blocks.AIR);
				}
			}
		}
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (Math.abs(dx) + Math.abs(dz) < 4) {
					b.set(x + dx, G, z + dz, Math.abs(dx) + Math.abs(dz) < 2 ? Blocks.COBBLESTONE : Blocks.COARSE_DIRT);
				}
			}
		}
		b.set(x, G + 1, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		int[][] seats = {{-4, 0}, {4, 0}, {-3, 3}, {3, 3}, {-3, -3}, {3, -3}, {0, 5}};
		for (int[] seat : seats) {
			b.set(x + seat[0], G + 1, z + seat[1], Blocks.SPRUCE_SLAB);
		}
	}

	/** Four walls with corner posts, a floor and a gabled roof whose ridge runs along x. */
	private static void house(final Blueprint b, final int x0, final int z0, final int x1, final int z1, final int floor, final Block wall, final Block post,
		final Block roof, final Block ridge) {
		b.plot(x0 - 1, z0 - 1, x1 + 1, z1 + 1, floor, 9);
		b.box(x0, floor, z0, x1, floor, z1, Blocks.SPRUCE_PLANKS);
		for (int y = floor + 1; y <= floor + 3; y++) {
			for (int x = x0; x <= x1; x++) {
				for (int z = z0; z <= z1; z++) {
					boolean alongX = x == x0 || x == x1;
					boolean alongZ = z == z0 || z == z1;
					if (alongX && alongZ) {
						b.set(x, y, z, post);
					} else if (alongX || alongZ) {
						b.set(x, y, z, y == floor + 1 ? Blocks.COBBLESTONE : wall);
					}
				}
			}
		}
		int depth = z1 - z0 + 2;
		for (int step = 0; step * 2 <= depth; step++) {
			int y = floor + 4 + step;
			for (int x = x0 - 1; x <= x1 + 1; x++) {
				int north = z0 - 1 + step;
				int south = z1 + 1 - step;
				if (north == south) {
					b.set(x, y, north, ridge);
				} else if (north < south) {
					b.set(x, y, north, stair(roof, Direction.SOUTH));
					b.set(x, y, south, stair(roof, Direction.NORTH));
				}
			}
			for (int z = z0 + step; z <= z1 - step; z++) {
				b.set(x0, y, z, wall);
				b.set(x1, y, z, wall);
			}
		}
	}

	private static void door(final Blueprint b, final int x, final int y, final int z, final Direction out) {
		BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, out.getOpposite());
		b.set(x, y, z, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		b.set(x, y + 1, z, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
	}

	private static void houseOfNames(final Blueprint b) {
		house(b, -23, -14, -14, -7, G + 1, Blocks.STRIPPED_OAK_WOOD, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB);
		// an open front under the eaves: nobody should have to knock to give a word back
		b.box(-20, G + 2, -7, -17, G + 4, -7, Blocks.AIR);
		b.box(-20, G + 1, -6, -17, G + 1, -6, Blocks.SPRUCE_PLANKS);
		for (int x = -20; x <= -17; x++) {
			b.set(x, G + 1, -5, stair(Blocks.SPRUCE_STAIRS, Direction.NORTH));
		}
		for (int x = -22; x <= -15; x++) {
			b.set(x, G + 2, -13, Blocks.BOOKSHELF);
			b.set(x, G + 3, -13, x % 3 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.BOOKSHELF);
		}
		b.set(-22, G + 2, -12, Blocks.BOOKSHELF);
		b.set(-15, G + 2, -12, Blocks.BOOKSHELF);
		b.set(-23, G + 3, -10, Blocks.GLASS_PANE);
		b.set(-14, G + 3, -10, Blocks.GLASS_PANE);
		b.set(DESK.getX(), DESK.getY(), DESK.getZ(), WoodlandBlocks.NAME_DESK);
		b.set(-18, G + 5, -10, Blocks.SPRUCE_FENCE);
		b.set(-18, G + 4, -10, hanging());
		b.set(-21, G + 2, -6, Blocks.POTTED_FERN);
		b.box(-20, G + 2, -11, -17, G + 2, -11, Blocks.AIR);
		b.set(-21, G + 2, -9, Blocks.DARK_OAK_SLAB);
	}

	private static void cottage(final Blueprint b) {
		house(b, 13, -15, 19, -10, G + 1, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.SPRUCE_LOG, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB);
		door(b, 17, G + 2, -10, Direction.SOUTH);
		b.set(17, G + 1, -9, stair(Blocks.COBBLESTONE_STAIRS, Direction.NORTH));
		b.set(15, G + 3, -10, Blocks.GLASS_PANE);
		b.set(13, G + 3, -12, Blocks.GLASS_PANE);
		b.set(19, G + 3, -12, Blocks.GLASS_PANE);
		BlockState bed = Blocks.BED.blue().defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
		b.set(14, G + 2, -13, bed.setValue(BedBlock.PART, BedPart.FOOT));
		b.set(14, G + 2, -14, bed.setValue(BedBlock.PART, BedPart.HEAD));
		b.set(18, G + 2, -14, Blocks.CHEST.defaultBlockState());
		b.set(16, G + 5, -12, Blocks.SPRUCE_FENCE);
		b.set(16, G + 4, -12, hanging());
	}

	private static void stall(final Blueprint b) {
		b.box(-18, G, 12, -13, G, 16, Blocks.COARSE_DIRT);
		for (int x : new int[] {-18, -13}) {
			b.box(x, G + 1, 13, x, G + 3, 13, Blocks.SPRUCE_FENCE);
			b.box(x, G + 1, 16, x, G + 3, 16, Blocks.SPRUCE_FENCE);
		}
		for (int x = -18; x <= -13; x++) {
			Block cloth = x % 2 == 0 ? Blocks.WOOL.brown() : Blocks.WOOL.white();
			b.box(x, G + 4, 13, x, G + 4, 16, cloth);
			b.set(x, G + 3, 12, cloth);
		}
		for (int x = -17; x <= -14; x++) {
			b.set(x, G + 1, 13, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
		}
		b.set(-17, G + 1, 16, Blocks.BARREL).set(-16, G + 1, 16, Blocks.BARREL).set(-17, G + 2, 16, Blocks.BARREL);
		b.set(-14, G + 1, 16, Blocks.COMPOSTER).set(-15, G + 3, 14, hanging());
	}

	private static void workshop(final Blueprint b) {
		int f = WORKSHOP.getY() - 1;
		b.plot(29, -19, 36, -10, f, 8);
		b.box(30, f, -18, 35, f, -13, Blocks.SPRUCE_PLANKS);
		for (int x : new int[] {30, 35}) {
			b.box(x, f + 1, -18, x, f + 4, -18, Blocks.STRIPPED_OAK_LOG);
			b.box(x, f + 1, -13, x, f + 3, -13, Blocks.STRIPPED_OAK_LOG);
		}
		b.box(31, f + 1, -18, 34, f + 3, -18, Blocks.OAK_PLANKS);
		b.box(29, f + 5, -19, 36, f + 5, -17, Blocks.DARK_OAK_SLAB);
		b.box(29, f + 4, -16, 36, f + 4, -12, Blocks.DARK_OAK_SLAB);
		b.set(32, f + 1, -16, WoodlandBlocks.WORKBENCH);
		b.set(31, f + 1, -17, log(Blocks.OAK_LOG, Direction.Axis.X)).set(34, f + 1, -17, Blocks.CHEST);
		b.set(34, f + 1, -14, log(Blocks.BIRCH_LOG, Direction.Axis.Z)).set(34, f + 1, -15, log(Blocks.BIRCH_LOG, Direction.Axis.Z));
		b.set(34, f + 2, -15, log(Blocks.BIRCH_LOG, Direction.Axis.Z)).set(33, f + 4, -15, Blocks.AIR);
	}

	private static void landing(final Blueprint b) {
		int y = ValleyShape.WATER + 1;
		b.plot(38, 8, 42, 12, y, 5);
		for (int x = 41; x <= 46; x++) {
			b.box(x, y, 9, x, y, 11, Blocks.SPRUCE_PLANKS);
		}
		for (int z : new int[] {9, 11}) {
			b.box(46, y - 3, z, 46, y + 1, z, Blocks.SPRUCE_FENCE);
		}
		b.set(46, y + 2, 9, Blocks.LANTERN).set(39, y + 1, 12, Blocks.BARREL);
	}

	private static void garden(final Blueprint b) {
		int f = GARDEN.getY() - 1;
		b.plot(-53, 8, -41, 19, f, 8);
		Block[] flowers = {Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.PINK_TULIP, Blocks.ALLIUM, Blocks.AZURE_BLUET};
		for (int x = -52; x <= -42; x++) {
			for (int z = 9; z <= 18; z++) {
				if (x == -52 || x == -42 || z == 9 || z == 18) {
					if (z != 18 || x < -47 || x > -45) {
						b.set(x, f + 1, z, Blocks.SPRUCE_FENCE);
					}
				} else if (z % 3 == 1 && x != -47) {
					b.set(x, f + 1, z, flowers[Math.floorMod(x * 2 + z, flowers.length)]);
				} else {
					b.set(x, f, z, z % 3 == 2 || x == -47 ? Blocks.DIRT_PATH : Blocks.MOSS_BLOCK);
				}
			}
		}
		b.set(-43, f + 1, 11, Blocks.COMPOSTER).set(-52, f + 2, 9, Blocks.LANTERN).set(-42, f + 2, 18, Blocks.LANTERN);
	}

	private static void teahouse(final Blueprint b) {
		int f = TEAHOUSE.getY() - 1;
		b.plot(-39, 29, -29, 39, f, 8);
		b.box(-38, f, 31, -30, f, 38, Blocks.DARK_OAK_PLANKS);
		for (int x : new int[] {-38, -30}) {
			for (int z : new int[] {31, 38}) {
				b.box(x, f + 1, z, x, f + 3, z, Blocks.STRIPPED_DARK_OAK_LOG);
			}
		}
		for (int step = 0; step < 4; step++) {
			b.box(-39 + step, f + 4 + step, 30 + step, -29 - step, f + 4 + step, 39 - step, step == 3 ? Blocks.MOSS_BLOCK : Blocks.DARK_OAK_PLANKS);
			if (step < 3) {
				b.box(-38 + step, f + 4 + step, 31 + step, -30 - step, f + 4 + step, 38 - step, Blocks.AIR);
			}
		}
		b.set(-34, f + 1, 37, Blocks.SMOKER).set(-33, f + 1, 37, Blocks.BARREL).set(-35, f + 1, 37, Blocks.WATER_CAULDRON.defaultBlockState());
		b.set(-36, f + 1, 34, WoodlandBlocks.STUMP_TABLE).set(-32, f + 1, 34, WoodlandBlocks.STUMP_TABLE);
		b.set(-34, f + 5, 35, Blocks.DARK_OAK_FENCE).set(-34, f + 6, 35, Blocks.DARK_OAK_FENCE).set(-34, f + 4, 35, hanging());
	}

	private static void post(final Blueprint b) {
		int f = POST.getY() - 1;
		b.plot(-18, -54, -10, -46, f, 9);
		b.box(-16, f, -52, -12, f, -49, Blocks.MOSSY_COBBLESTONE);
		b.box(-14, f + 1, -51, -14, f + 6, -51, Blocks.SPRUCE_LOG);
		b.set(-13, f + 6, -51, Blocks.SPRUCE_FENCE).set(-15, f + 6, -51, Blocks.SPRUCE_FENCE);
		b.set(-13, f + 5, -51, hanging()).set(-15, f + 5, -51, hanging());
		for (int x = -16; x <= -12; x += 4) {
			b.set(x, f + 1, -51, Blocks.BARREL).set(x, f + 2, -51, Blocks.BARREL).set(x, f + 3, -51, Blocks.SPRUCE_SLAB);
		}
		b.set(-16, f + 1, -49, Blocks.LECTERN);
	}

	private static void stage(final Blueprint b) {
		int y = ValleyShape.WATER + 1;
		b.plot(2, 71, 9, 75, y, 7);
		b.box(2, y, 75, 8, y, 79, Blocks.OAK_PLANKS);
		for (int x : new int[] {2, 8}) {
			b.box(x, y - 4, 79, x, y + 1, 79, Blocks.OAK_FENCE);
			b.set(x, y + 2, 79, Blocks.LANTERN);
		}
	}
}
