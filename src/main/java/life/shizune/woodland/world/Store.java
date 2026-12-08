package life.shizune.woodland.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The badger's shop: a stall under a striped cloth, a longer stall, a shop with a roof, and at last one with rooms to
 * spare. It grows with every chestnut that crosses the counter, either way, and with nothing else.
 */
public final class Store {
	/** Chestnuts that have crossed the counter before each next form. */
	private static final int[] TRADED = {1500, 6000, 15000};
	/** Where the valley counts them. */
	public static final String COUNT = "traded";
	private static final int G = ValleyShape.GROUND;

	public static final Site SITE = new Site("shop", Store::plan, code -> Map.of(), new BlockPos(-8, G + 1, 12), new BlockPos(-13, G + 1, 15));

	private Store() {
	}

	/** Which form stands there: 0 to 3. */
	public static int stage(final Ledger valley) {
		return valley.count(SITE.built());
	}

	/** Chestnuts still to cross the counter before the next form; zero when there is none. */
	public static int left(final Ledger valley) {
		int wanted = valley.count(SITE.wanted());
		return wanted >= TRADED.length ? 0 : TRADED[wanted] - valley.count(COUNT);
	}

	public static void traded(final MinecraftServer server, final int chestnuts) {
		Valley.change(server, l -> {
			Ledger next = l.with(COUNT, l.count(COUNT) + chestnuts);
			while (next.count(SITE.wanted()) < TRADED.length && next.count(COUNT) >= TRADED[next.count(SITE.wanted())]) {
				next = next.with(SITE.wanted(), next.count(SITE.wanted()) + 1);
			}
			return next;
		});
	}

	/** Where the shopkeeper stands: behind the counter, wherever that is now. */
	public static BlockPos keeper(final Ledger valley) {
		return new BlockPos(-15, G + 1, stage(valley) >= 2 ? 16 : 14);
	}

	private static BlockState hanging() {
		return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
	}

	private static Block cloth(final int x) {
		return x % 2 == 0 ? Blocks.WOOL.brown() : Blocks.WOOL.white();
	}

	private static void counter(final Blueprint b, final int x0, final int x1, final int z) {
		for (int x = x0; x <= x1; x++) {
			b.set(x, G + 1, z, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
		}
	}

	static Map<BlockPos, BlockState> plan(final int stage) {
		Blueprint b = new Blueprint();
		if (stage < 2) {
			stall(b, stage == 0 ? -13 : -9);
		} else {
			shop(b, stage > 2);
		}
		return b.blocks();
	}

	/** Posts, a cloth over them and a counter, from the west post to the east one. */
	private static void stall(final Blueprint b, final int east) {
		b.box(-18, G, 12, east, G, 16, Blocks.COARSE_DIRT);
		for (int x = -18; x <= east; x++) {
			if (x == -18 || x == -13 || x == east) {
				b.box(x, G + 1, 13, x, G + 3, 13, Blocks.SPRUCE_FENCE);
				b.box(x, G + 1, 16, x, G + 3, 16, Blocks.SPRUCE_FENCE);
			}
			b.box(x, G + 4, 13, x, G + 4, 16, cloth(x));
			b.set(x, G + 3, 12, cloth(x));
		}
		counter(b, -17, -14, 13);
		b.set(-17, G + 1, 16, Blocks.BARREL).set(-16, G + 1, 16, Blocks.BARREL).set(-17, G + 2, 16, Blocks.BARREL);
		b.set(-14, G + 1, 16, Blocks.COMPOSTER).set(-15, G + 3, 14, hanging());
		if (east > -13) {
			counter(b, -12, -10, 13);
			b.set(-12, G + 2, 13, Blocks.POTTED_FERN).set(-10, G + 2, 13, Furniture.of("clay_vase"));
			b.set(-12, G + 1, 16, Blocks.BARREL).set(-11, G + 1, 16, Furniture.of("found_shelf")).set(-10, G + 1, 16, Furniture.of("found_shelf"));
			b.set(-11, G + 3, 14, hanging()).set(-12, G + 2, 16, Furniture.of("moss_lantern"));
		}
	}

	/** Four walls and an open front; the large one has rooms over it and one to the side for the furniture. */
	private static void shop(final Blueprint b, final boolean large) {
		Carpentry.Look look = new Carpentry.Look(Blocks.STRIPPED_OAK_WOOD, Blocks.DARK_OAK_LOG, Blocks.COBBLESTONE, Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, 0);
		List<Carpentry.Wing> wings = new ArrayList<>(List.of(new Carpentry.Wing(-18, 12, -10, 18, large ? G + 7 : G + 3, true)));
		if (large) {
			wings.add(new Carpentry.Wing(-10, 12, -5, 17, G + 3, true));
		}
		Carpentry.raise(b, G, wings, look);
		b.box(-16, G + 1, 12, -12, G + 3, 12, Blocks.CAVE_AIR);
		for (int x = -17; x <= -11; x++) {
			b.set(x, G + 4, 12, Blocks.DARK_OAK_PLANKS).set(x, G + 3, 11, cloth(x));
		}
		for (int z = 14; z <= 16; z += 2) {
			b.set(-18, G + 2, z, Blocks.GLASS_PANE);
			if (!large) {
				b.set(-10, G + 2, z, Blocks.GLASS_PANE);
			}
		}
		counter(b, -17, -13, 15);
		b.set(-17, G + 2, 15, Furniture.of("moss_lantern")).set(-13, G + 2, 15, Blocks.POTTED_FERN);
		b.box(-17, G + 1, 17, -16, G + 2, 17, Blocks.BARREL).box(-14, G + 1, 17, -12, G + 1, 17, Blocks.BARREL);
		b.box(-14, G + 2, 17, -12, G + 2, 17, Blocks.BOOKSHELF);
		b.set(-11, G + 1, 17, Furniture.of("found_shelf")).set(-11, G + 1, 13, Furniture.of("stump_table")).set(-11, G + 2, 13, Furniture.of("clay_vase"));
		for (int x = -17; x <= -11; x++) {
			b.set(x, G + 4, 14, Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, net.minecraft.core.Direction.Axis.X));
		}
		b.set(-15, G + 3, 14, hanging()).set(-12, G + 3, 14, hanging());
		if (large) {
			upstairs(b);
		}
	}

	private static void upstairs(final Blueprint b) {
		b.box(-17, G + 4, 13, -11, G + 4, 17, Blocks.SPRUCE_PLANKS);
		for (int x = -16; x <= -12; x += 2) {
			b.set(x, G + 6, 12, Blocks.GLASS_PANE);
		}
		b.set(-18, G + 6, 15, Blocks.GLASS_PANE).set(-14, G + 5, 14, Blocks.LANTERN).set(-11, G + 5, 17, Blocks.BARREL);
		// the side room, where the furniture stands about as if somebody lived there
		b.box(-10, G + 1, 14, -10, G + 2, 15, Blocks.CAVE_AIR);
		b.set(-8, G + 2, 12, Blocks.GLASS_PANE).set(-7, G + 2, 12, Blocks.GLASS_PANE).set(-5, G + 2, 14, Blocks.GLASS_PANE).set(-5, G + 2, 15, Blocks.GLASS_PANE);
		b.box(-9, G + 4, 14, -6, G + 4, 14, Blocks.STRIPPED_OAK_LOG).set(-8, G + 3, 14, hanging());
		b.set(-9, G + 1, 16, Furniture.of("tea_stove")).set(-7, G + 1, 16, Furniture.of("stump_table")).set(-7, G + 2, 16, Furniture.of("book_pile"));
		b.set(-6, G + 1, 16, Furniture.of("bark_stool")).set(-6, G + 1, 13, Furniture.of("leaf_screen")).set(-8, G + 1, 14, Furniture.of("reed_mat")).set(-7, G + 1, 14, Furniture.of("reed_mat"));
	}
}
