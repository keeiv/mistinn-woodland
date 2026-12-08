package life.shizune.woodland.world;

import java.util.Map;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * 影繪館, the House of Shadows behind the bell. When a word goes back to the forest its shadow stays on the page, and the
 * walls are papered with those pages. It grows with the words that are back, and with nothing else.
 */
public final class Hall {
	/** Words that are back before each form. */
	private static final int[] WORDS = {8, 36, 84};
	private static final int G = ValleyShape.GROUND;
	private static final int WEST = -3;
	private static final int EAST = 9;
	private static final int NORTH = -32;
	private static final int SOUTH = -20;
	private static final int X = (WEST + EAST) / 2;
	private static final int Z = (NORTH + SOUTH) / 2;

	public static final Site SITE = new Site("hall", Hall::plan, code -> Map.of(), new BlockPos(X - 3, G + 1, SOUTH + 2), new BlockPos(X, G + 1, Z));
	/** Where somebody stands who has come to look. */
	public static final BlockPos INSIDE = new BlockPos(X + 2, G + 1, Z + 3);

	private Hall() {
	}

	/** Which form stands there: 0 for none, up to 3. */
	public static int stage(final Ledger valley) {
		return valley.count(SITE.built());
	}

	/** Words still missing before the next form; zero when there is none. */
	public static int left(final Ledger valley) {
		int wanted = valley.count(SITE.wanted());
		return wanted >= WORDS.length ? 0 : Math.max(0, WORDS[wanted] - valley.many("name/"));
	}

	/** Asks for as much of it as there are words for. */
	static void want(final MinecraftServer server) {
		Ledger valley = Valley.of(server);
		int wanted = valley.count(SITE.wanted());
		if (wanted < WORDS.length && valley.many("name/") >= WORDS[wanted]) {
			Valley.change(server, l -> l.with(SITE.wanted(), wanted + 1));
		}
	}

	private static BlockState beam(final Direction.Axis axis) {
		return Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
	}

	static Map<BlockPos, BlockState> plan(final int stage) {
		Blueprint b = new Blueprint();
		if (stage == 0) {
			return b.blocks();
		}
		int top = stage == 1 ? G + 5 : G + 7;
		b.plot(WEST - 1, NORTH - 1, EAST + 1, SOUTH + 1, G, top - G + 6);
		b.box(WEST, G, NORTH, EAST, G, SOUTH, Blocks.STRIPPED_DARK_OAK_WOOD);
		b.box(WEST + 1, G, NORTH + 1, EAST - 1, G, SOUTH - 1, Blocks.SPRUCE_PLANKS);
		for (int x = WEST; x <= EAST; x++) {
			for (int z = NORTH; z <= SOUTH; z++) {
				boolean alongX = z == NORTH || z == SOUTH;
				boolean alongZ = x == WEST || x == EAST;
				if (alongX || alongZ) {
					wall(b, x, z, top, alongX && alongZ, stage > 1);
				}
			}
		}
		roof(b, top, stage > 2);
		// the way in, under a small roof of its own
		b.box(X - 1, G + 1, SOUTH, X + 1, G + 2, SOUTH, Blocks.CAVE_AIR);
		b.box(X - 1, G + 3, SOUTH, X + 1, G + 3, SOUTH, beam(Direction.Axis.X).getBlock());
		for (int x = X - 1; x <= X + 1; x++) {
			b.set(x, G + 3, SOUTH, beam(Direction.Axis.X));
			b.set(x, G + 3, SOUTH + 1, Blocks.DARK_OAK_SLAB);
			b.set(x, G, SOUTH + 1, Blocks.DIRT_PATH).set(x, G, SOUTH + 2, Blocks.DIRT_PATH);
		}
		for (int x = X - 2; x <= X + 2; x += 4) {
			b.set(x, G + 3, SOUTH + 1, Blocks.DARK_OAK_SLAB).set(x, G + 2, SOUTH + 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
		}
		inside(b, stage);
		return b.blocks();
	}

	/** Pages between a sill and a beam; the taller hall has a second band of them over the first. */
	private static void wall(final Blueprint b, final int x, final int z, final int top, final boolean corner, final boolean tall) {
		for (int y = G + 1; y < top; y++) {
			b.set(x, y, z, corner ? Blocks.STRIPPED_DARK_OAK_LOG : Furniture.of(y == G + 1 ? "paper_wall_foot" : y == top - 1 ? "paper_wall_head" : "paper_wall"));
		}
		if (tall && corner) {
			b.set(x, top, z, Blocks.STRIPPED_DARK_OAK_LOG);
		}
	}

	/** Steps in to the middle; the last form has a lantern of pages on top, seen from everywhere in the clearing. */
	private static void roof(final Blueprint b, final int top, final boolean crowned) {
		for (int step = -1; step <= 5; step++) {
			int y = top + (step + 1) / 2;
			Block tile = (step + 1) % 2 == 0 ? Blocks.DARK_OAK_SLAB : null;
			for (int x = WEST + step; x <= EAST - step; x++) {
				for (int z = NORTH + step; z <= SOUTH - step; z++) {
					if (x == WEST + step || x == EAST - step || z == NORTH + step || z == SOUTH - step) {
						b.set(x, y, z, tile == null ? Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP) : tile.defaultBlockState());
					}
				}
			}
		}
		if (!crowned) {
			b.set(X, top + 3, Z, Blocks.DARK_OAK_SLAB);
			return;
		}
		b.box(X - 2, top + 2, Z - 2, X + 2, top + 2, Z + 2, Blocks.STRIPPED_DARK_OAK_WOOD).box(X - 1, top + 2, Z - 1, X + 1, top + 2, Z + 1, Blocks.AIR);
		b.box(X - 2, top + 3, Z - 2, X + 2, top + 4, Z + 2, Furniture.of("paper_wall")).box(X - 1, top + 3, Z - 1, X + 1, top + 4, Z + 1, Blocks.AIR);
		for (int x = X - 2; x <= X + 2; x += 4) {
			b.box(x, top + 3, Z - 2, x, top + 4, Z - 2, Blocks.STRIPPED_DARK_OAK_LOG).box(x, top + 3, Z + 2, x, top + 4, Z + 2, Blocks.STRIPPED_DARK_OAK_LOG);
		}
		b.box(X - 3, top + 5, Z - 3, X + 3, top + 5, Z + 3, Blocks.DARK_OAK_SLAB).box(X - 1, top + 6, Z - 1, X + 1, top + 6, Z + 1, Blocks.DARK_OAK_SLAB);
		b.box(X - 1, top + 5, Z - 1, X + 1, top + 5, Z + 1, Blocks.DARK_OAK_PLANKS);
	}

	private static void inside(final Blueprint b, final int stage) {
		b.box(X - 1, G, Z - 1, X + 1, G, Z + 1, Blocks.STRIPPED_DARK_OAK_WOOD);
		b.set(X, G + 1, Z, Blocks.STRIPPED_DARK_OAK_LOG).set(X, G + 2, Z, Furniture.of("great_shadow_lamp"));
		for (int[] seat : new int[][] {{X - 3, Z + 2}, {X + 3, Z - 2}, {X - 3, Z - 2}, {X + 3, Z + 2}}) {
			b.set(seat[0], G + 1, seat[1], Furniture.of("indigo_cushion"));
		}
		if (stage > 1) {
			b.box(X - 3, G + 1, Z + 4, X - 3, G + 1, Z + 4, Furniture.of("book_pile")).box(X + 4, G + 1, Z + 4, X + 4, G + 1, Z + 4, Furniture.of("fern_stand"));
			b.set(X - 4, G + 1, Z - 4, Furniture.of("fern_stand")).set(X + 4, G + 1, Z - 4, Furniture.of("book_pile"));
		}
	}
}
