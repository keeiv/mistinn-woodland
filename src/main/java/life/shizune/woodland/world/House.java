package life.shizune.woodland.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import life.shizune.woodland.registry.Wallpapers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The traveller's house, from the one room it starts as to the whole of it. It grows to the north and the east, away from
 * the bell's tree, and the door stays where it was.
 */
public final class House {
	/** What each piece of building on costs, in chestnuts: the big room, the back room, the east room, the glasshouse, upstairs, the cellar. */
	private static final int[] PRICES = {400, 900, 1800, 3200, 5000, 8000};
	public static final int MOST = PRICES.length;
	/** What can be chosen about it, in the order it is kept in. */
	public static final List<String> PARTS = List.of("wall", "roof", "door", "floor", "paper");
	/** What changing one of those costs while the house is not paid off. */
	public static final int RESTYLE = 60;

	private static final int F = ValleyShape.GROUND + 1;
	private static final int BITS = 4;
	/** The last of the {@link #PARTS}: which paper the rooms have, with none at nought. */
	private static final int PAPER = 4;

	private static final List<Block> WALLS = List.of(Blocks.STRIPPED_SPRUCE_WOOD, Blocks.CALCITE, Blocks.BIRCH_PLANKS, Blocks.BRICKS, Blocks.MUD_BRICKS, Blocks.STRIPPED_CHERRY_WOOD,
		Blocks.DYED_TERRACOTTA.cyan(), Blocks.MOSSY_STONE_BRICKS);
	private static final List<Block> POSTS = List.of(Blocks.SPRUCE_LOG, Blocks.DARK_OAK_LOG, Blocks.STRIPPED_SPRUCE_LOG, Blocks.OAK_LOG, Blocks.DARK_OAK_LOG, Blocks.CHERRY_LOG,
		Blocks.SPRUCE_LOG, Blocks.OAK_LOG);
	private static final List<Block> ROOFS = List.of(Blocks.SPRUCE_STAIRS, Blocks.DARK_OAK_STAIRS, Blocks.MANGROVE_STAIRS, Blocks.DEEPSLATE_TILE_STAIRS,
		Blocks.CUT_COPPER_STAIRS.waxed().oxidized(), Blocks.CHERRY_STAIRS, Blocks.BAMBOO_MOSAIC_STAIRS, Blocks.BRICK_STAIRS);
	private static final List<Block> RIDGES = List.of(Blocks.SPRUCE_SLAB, Blocks.DARK_OAK_SLAB, Blocks.MANGROVE_SLAB, Blocks.DEEPSLATE_TILE_SLAB,
		Blocks.CUT_COPPER_SLAB.waxed().oxidized(), Blocks.CHERRY_SLAB, Blocks.BAMBOO_MOSAIC_SLAB, Blocks.BRICK_SLAB);
	private static final List<Block> DOORS = List.of(Blocks.SPRUCE_DOOR, Blocks.OAK_DOOR, Blocks.BIRCH_DOOR, Blocks.DARK_OAK_DOOR, Blocks.CHERRY_DOOR, Blocks.MANGROVE_DOOR,
		Blocks.WARPED_DOOR, Blocks.BAMBOO_DOOR);
	private static final List<Block> FLOORS = List.of(Blocks.SPRUCE_PLANKS, Blocks.OAK_PLANKS, Blocks.BIRCH_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.CHERRY_PLANKS,
		Blocks.BAMBOO_MOSAIC, Blocks.PALE_OAK_PLANKS, Blocks.POLISHED_ANDESITE);

	public static final Site SITE = new Site("house", House::plan, House::fittings, new BlockPos(19, F + 1, -9), new BlockPos(19, F, -14));

	private House() {
	}

	/** How much of the house a code stands for. */
	public static int stage(final int code) {
		return Math.min(code & (1 << BITS) - 1, MOST);
	}

	/** Which of the choices a code holds for one of the {@link #PARTS}. */
	public static int choice(final int code, final int part) {
		return (code >> BITS * (part + 1) & (1 << BITS) - 1) % choices(part);
	}

	public static int with(final int code, final int part, final int choice) {
		int shift = BITS * (part + 1);
		return code & ~((1 << BITS) - 1 << shift) | choice << shift;
	}

	/** How many things there are to choose from for a part. */
	public static int choices(final int part) {
		return part == PAPER ? Wallpapers.ALL.size() + 1 : WALLS.size();
	}

	/** What a choice looks like in the hand; not for paper, which has none. */
	public static Block shown(final int part, final int choice) {
		return List.of(WALLS, ROOFS, DOORS, FLOORS).get(part).get(choice);
	}

	/** Everything there can be paper on. */
	public static List<Block> papered() {
		return Stream.concat(WALLS.stream(), Stream.of(Blocks.COBBLESTONE)).toList();
	}

	/** The price of the next piece after a stage. */
	public static int price(final int stage) {
		return PRICES[stage];
	}

	static Map<BlockPos, BlockState> plan(final int code) {
		int stage = stage(code);
		Carpentry.Look look = new Carpentry.Look(WALLS.get(choice(code, 0)), POSTS.get(choice(code, 0)), Blocks.COBBLESTONE, FLOORS.get(choice(code, 3)),
			ROOFS.get(choice(code, 1)), RIDGES.get(choice(code, 1)), choice(code, PAPER));
		Blueprint b = new Blueprint();
		List<Carpentry.Wing> wings = new ArrayList<>();
		wings.add(stage == 0 ? new Carpentry.Wing(13, -15, 19, -10, F + 3, true) : new Carpentry.Wing(13, -17, 21, -10, stage >= 5 ? F + 7 : F + 3, true));
		if (stage >= 2) {
			wings.add(new Carpentry.Wing(14, -24, 20, -17, F + 3, false));
		}
		if (stage >= 3) {
			wings.add(new Carpentry.Wing(21, -17, 26, -11, F + 3, true));
		}
		Carpentry.raise(b, F, wings, look);
		if (stage >= 4) {
			glasshouse(b);
		}
		if (stage >= 6) {
			cellar(b);
		}
		Carpentry.door(b, 17, F + 1, -10, DOORS.get(choice(code, 2)), Direction.SOUTH);
		b.set(17, F, -9, Blocks.COBBLESTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
		windows(b, stage);
		if (stage < 5) {
			beam(b, -12, 14, stage == 0 ? 18 : 20);
		}
		if (stage >= 1 && stage < 5) {
			beam(b, -15, 14, 20);
		}
		if (stage >= 2) {
			beam(b, -21, 15, 19);
			b.box(16, F + 1, -17, 18, F + 2, -17, Blocks.CAVE_AIR);
		}
		if (stage >= 3) {
			b.box(21, F + 1, -16, 21, F + 2, -15, Blocks.CAVE_AIR);
		}
		if (stage >= 4) {
			b.box(20, F + 1, -21, 20, F + 2, -20, Blocks.CAVE_AIR);
			b.box(23, F + 1, -17, 24, F + 2, -17, Blocks.CAVE_AIR);
		}
		if (stage >= 5) {
			upstairs(b, look.floor());
		}
		if (stage >= 6) {
			wayDown(b);
		}
		return b.blocks();
	}

	private static void beam(final Blueprint b, final int z, final int x0, final int x1) {
		for (int x = x0; x <= x1; x++) {
			b.set(x, F + 4, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
		}
	}

	private static void pane(final Blueprint b, final int x, final int y, final int z) {
		b.set(x, y, z, Blocks.GLASS_PANE);
	}

	private static void windows(final Blueprint b, final int stage) {
		pane(b, 15, F + 2, -10);
		pane(b, 13, F + 2, -12);
		if (stage == 0) {
			pane(b, 19, F + 2, -12);
			return;
		}
		pane(b, 19, F + 2, -10);
		pane(b, 13, F + 2, -15);
		if (stage < 3) {
			pane(b, 21, F + 2, -12);
			pane(b, 21, F + 2, -15);
		} else {
			pane(b, 23, F + 2, -11);
			pane(b, 24, F + 2, -11);
			pane(b, 26, F + 2, -14);
		}
		if (stage >= 2) {
			pane(b, 16, F + 2, -24);
			pane(b, 18, F + 2, -24);
			pane(b, 14, F + 2, -20);
			pane(b, 14, F + 2, -22);
		}
		if (stage == 2 || stage == 3) {
			pane(b, 20, F + 2, -20);
			pane(b, 20, F + 2, -22);
		}
		if (stage >= 5) {
			for (int x = 15; x <= 19; x += 2) {
				pane(b, x, F + 6, -10);
			}
			pane(b, 13, F + 6, -12);
			pane(b, 13, F + 6, -15);
			pane(b, 13, F + 9, -14);
			pane(b, 13, F + 9, -13);
			pane(b, 21, F + 9, -14);
			pane(b, 21, F + 9, -13);
		}
	}

	/** Glass on a low wall, over beds of dark earth where things grow whatever the season. */
	private static void glasshouse(final Blueprint b) {
		// its west and south walls are the house's own, and the house's eaves cover its first row on both sides
		for (int x = 21; x <= 26; x++) {
			for (int z = -24; z <= -18; z++) {
				boolean wall = x == 26 || z == -24;
				boolean frame = x == 26 && z % 3 == 0 || z == -24 && (x == 23 || x == 26);
				b.set(x, F, z, wall ? Blocks.COBBLESTONE : x == 23 || z == -18 ? Blocks.MUD_BRICKS : Blocks.PODZOL);
				for (int y = F + 1; y <= F + 3; y++) {
					b.set(x, y, z, !wall ? Blocks.AIR : frame ? Blocks.STRIPPED_SPRUCE_LOG : y == F + 1 ? Blocks.MUD_BRICKS : Blocks.GLASS);
				}
				if (x > 21 && z < -18) {
					b.set(x, F + 4, z, x == 23 || wall ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.GLASS);
				}
			}
		}
	}

	/** The upper floor, and the stairs along the east wall with room over them to climb. */
	private static void upstairs(final Blueprint b, final Block floor) {
		b.box(14, F + 4, -16, 20, F + 4, -11, floor);
		b.set(20, F + 1, -11, Blocks.SPRUCE_SLAB);
		b.box(20, F + 2, -11, 20, F + 3, -11, Blocks.CAVE_AIR);
		for (int i = 0; i < 4; i++) {
			int z = -12 - i;
			b.box(20, F + 2 + i, z, 20, F + 6, z, Blocks.CAVE_AIR);
			b.set(20, F + 1 + i, z, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
		}
		b.box(19, F + 1, -11, 19, F + 2, -11, Blocks.CAVE_AIR);
	}

	/** Stone walls under the two older rooms. */
	private static void cellar(final Blueprint b) {
		b.box(13, F - 4, -24, 21, F - 1, -10, Blocks.STONE_BRICKS);
		b.box(14, F - 4, -23, 20, F - 4, -11, Blocks.POLISHED_ANDESITE);
		b.box(14, F - 3, -23, 20, F - 1, -11, Blocks.AIR);
		for (int z = -20; z <= -14; z += 3) {
			b.box(17, F - 3, z, 17, F - 1, z, Blocks.STRIPPED_SPRUCE_LOG);
		}
	}

	/** Steps down along the back room's west wall. */
	private static void wayDown(final Blueprint b) {
		for (int i = 0; i < 4; i++) {
			int z = -19 - i;
			b.box(15, F - i, z, 15, F + 2, z, Blocks.CAVE_AIR);
			b.set(15, F - i, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
		}
	}

	/** Small things that come with a new room and are the traveller's to move. */
	static Map<BlockPos, BlockState> fittings(final int code) {
		Blueprint b = new Blueprint();
		BlockState lamp = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
		switch (stage(code)) {
			case 1 -> b.set(18, F + 3, -15, lamp);
			case 2 -> b.set(17, F + 3, -21, lamp).set(19, F + 1, -23, Blocks.BOOKSHELF).set(18, F + 1, -23, Blocks.BOOKSHELF);
			case 3 -> b.set(25, F + 1, -16, Blocks.BARREL).set(25, F + 2, -16, Blocks.LANTERN);
			case 4 -> b.set(21, F + 1, -18, Blocks.COMPOSTER).set(25, F + 1, -18, Blocks.LANTERN);
			case 5 -> b.set(14, F + 5, -16, Blocks.CHEST).set(14, F + 5, -11, Blocks.LANTERN).set(18, F + 5, -16, Blocks.LANTERN);
			case 6 -> {
				for (int z = -22; z <= -12; z += 5) {
					b.set(19, F - 1, z, lamp);
				}
				for (int z = -23; z <= -20; z++) {
					b.set(20, F - 3, z, Blocks.BARREL).set(20, F - 2, z, Blocks.BARREL);
				}
			}
			default -> {
				// the first room has its bed, its chest and its lamp from the start
			}
		}
		return b.blocks();
	}
}
