package life.shizune.woodland.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;

/** How the houses of those who had none are put together, each after whoever lives in it. */
final class Cabins {
	private static final Block VERDIGRIS = Blocks.COPPER_BLOCK.waxed().oxidized();
	private static final Block BAND = Blocks.CUT_COPPER.waxed().oxidized();
	/** Circles, as the greatest sum of squares that still belongs to them. */
	private static final int TINY = 2;
	private static final int SMALL = 5;
	private static final int ROUND = 10;
	private static final int WIDE = 17;

	private Cabins() {
	}

	/** A ring of wall with air inside it. */
	private static void ring(final Nook n, final Blueprint b, final int up, final int outer, final int inner, final Block block) {
		for (int x = -4; x <= 4; x++) {
			for (int z = -4; z <= 4; z++) {
				int far = x * x + z * z;
				if (far <= outer) {
					n.put(b, x, up, z, far > inner ? block : Blocks.AIR);
				}
			}
		}
	}

	private static void disc(final Nook n, final Blueprint b, final int up, final int outer, final Block block) {
		ring(n, b, up, outer, -1, block);
	}

	private static void door(final Nook n, final Blueprint b) {
		for (int up = 1; up <= 2; up++) {
			n.put(b, 0, up, 3, Blocks.AIR);
		}
	}

	private static void windows(final Nook n, final Blueprint b) {
		n.put(b, -2, 2, 2, Blocks.GLASS);
		n.put(b, 2, 2, 2, Blocks.GLASS);
		n.put(b, 0, 2, -3, Blocks.GLASS);
	}

	/** A teapot, with a spout that smokes. */
	static void teapot(final Nook n, final Blueprint b) {
		disc(n, b, 0, ROUND, Blocks.BRICKS);
		ring(n, b, 1, ROUND, SMALL, Blocks.TERRACOTTA);
		ring(n, b, 2, ROUND, SMALL, Blocks.TERRACOTTA);
		ring(n, b, 3, ROUND, SMALL, Blocks.TERRACOTTA);
		// the glaze has run
		for (int[] drip : new int[][] {{3, 1}, {-3, 0}, {1, -3}, {-2, 2}, {2, -2}, {-1, 3}}) {
			n.put(b, drip[0], 3, drip[1], VERDIGRIS);
		}
		disc(n, b, 4, ROUND, VERDIGRIS);
		disc(n, b, 5, SMALL, BAND);
		n.put(b, 0, 6, 0, Blocks.HONEYCOMB_BLOCK);
		door(n, b);
		windows(n, b);
		n.put(b, 4, 2, 0, Blocks.TERRACOTTA);
		n.put(b, 5, 2, 0, Blocks.TERRACOTTA);
		n.put(b, 5, 3, 0, Blocks.TERRACOTTA);
		n.put(b, 5, 4, 0, Blocks.CAMPFIRE);
		for (int[] handle : new int[][] {{-4, 3}, {-5, 3}, {-5, 2}, {-5, 1}, {-4, 1}}) {
			n.put(b, handle[0], handle[1], 0, Blocks.DARK_OAK_FENCE);
		}
		n.put(b, 0, 3, 0, Nook.hanging());
		n.thing(b, 0, 1, -2, "foot_warmer");
		n.thing(b, -2, 1, 0, "tea_stove");
		n.thing(b, -2, 1, -1, "tea_cabinet");
		n.thing(b, 2, 1, 0, "log_pile");
		n.thing(b, 2, 1, -1, "fruit_bowl");
		n.thing(b, 0, 1, 0, "rug_round");
	}

	/** A flowerpot with a whole bush in it. */
	static void flowerpot(final Nook n, final Blueprint b) {
		disc(n, b, 0, ROUND, Blocks.MOSS_BLOCK);
		for (int up = 1; up <= 3; up++) {
			ring(n, b, up, ROUND, SMALL, Blocks.TERRACOTTA);
		}
		disc(n, b, 4, WIDE, Blocks.TERRACOTTA);
		disc(n, b, 4, SMALL, Blocks.ROOTED_DIRT);
		ring(n, b, 5, WIDE, ROUND, Blocks.TERRACOTTA);
		disc(n, b, 5, ROUND, Blocks.MOSS_BLOCK);
		n.put(b, 0, 6, 0, Blocks.OAK_WOOD);
		n.put(b, 0, 7, 0, Blocks.OAK_WOOD);
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				for (int up = 7; up <= 10; up++) {
					int far = x * x + z * z + (up - 8) * (up - 8) * 2;
					if (far <= ROUND && (x != 0 || z != 0 || up > 7)) {
						Block leaf = Math.floorMod(x * 5 + z * 3 + up * 7, 3) == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES;
						n.put(b, x, up, z, leaf.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
					}
				}
			}
		}
		n.put(b, 2, 6, 1, Blocks.FERN);
		n.put(b, -2, 6, 1, Blocks.OXEYE_DAISY);
		n.put(b, 1, 6, -2, Blocks.FERN);
		n.put(b, -1, 6, 2, Blocks.AZURE_BLUET);
		door(n, b);
		windows(n, b);
		n.put(b, 0, 3, 4, Nook.hanging());
		n.put(b, 0, 3, 0, Nook.hanging());
		n.thing(b, 0, 1, -2, "leaf_mat");
		n.thing(b, -2, 1, 0, "planter");
		n.thing(b, -2, 1, -1, "fern_stand");
		n.thing(b, 2, 1, 0, "clay_vase");
		n.thing(b, 2, 1, -1, "moss_cushion");
	}

	/** A round room under one great lotus leaf. */
	static void leafUmbrella(final Nook n, final Blueprint b) {
		disc(n, b, 0, ROUND, Blocks.SPRUCE_PLANKS);
		ring(n, b, 1, ROUND, SMALL, Blocks.MUD_BRICKS);
		ring(n, b, 2, ROUND, SMALL, Blocks.GLASS);
		ring(n, b, 3, ROUND, SMALL, Blocks.GLASS);
		for (int x : new int[] {-2, 2}) {
			for (int z : new int[] {-2, 2}) {
				n.put(b, x, 2, z, Blocks.STRIPPED_SPRUCE_LOG);
				n.put(b, x, 3, z, Blocks.STRIPPED_SPRUCE_LOG);
			}
		}
		for (int x = -4; x <= 4; x++) {
			for (int z = -4; z <= 4; z++) {
				int far = x * x + z * z;
				Block leaf = x == 0 || z == 0 || Math.abs(x) == Math.abs(z) ? Blocks.WOOL.green() : Blocks.WOOL.cyan();
				// torn on one side, as on its owner's
				if (far > ROUND && far <= WIDE && (x < 2 || z < 2)) {
					n.put(b, x, 3, z, leaf);
				} else if (far <= ROUND) {
					n.put(b, x, 4, z, leaf);
				}
				if (far <= TINY) {
					n.put(b, x, 5, z, leaf);
				}
			}
		}
		n.put(b, 0, 6, 0, Blocks.WARPED_FENCE);
		n.put(b, 0, 7, 0, Blocks.WARPED_FENCE);
		door(n, b);
		n.put(b, 0, 3, 0, Nook.hanging());
		n.thing(b, 0, 1, -2, "reed_mat");
		n.thing(b, -2, 1, 0, "rain_drum");
		n.thing(b, -2, 1, -1, "music_stand");
		n.thing(b, 2, 1, 0, "puddle_mirror");
		n.thing(b, 2, 1, -1, "mushroom_lamp");
		n.thing(b, 0, 1, 0, "rug_rain");
	}

	/** A chestnut in its burr, split open at the front. */
	static void burr(final Nook n, final Blueprint b) {
		for (int x = -4; x <= 4; x++) {
			for (int z = -4; z <= 4; z++) {
				for (int up = 0; up <= 5; up++) {
					double far = Math.sqrt(x * x + z * z + (up - 0.6) * (up - 0.6) * 0.8);
					boolean spine = far >= 3.6 && far < 4.35 && up > 0 && Math.floorMod(x * 7 + z * 11 + up * 5, 4) == 0 && z < 2;
					if (far < 3.6 && up == 0) {
						n.put(b, x, up, z, Blocks.DARK_OAK_PLANKS);
					} else if (far < 2.6) {
						n.put(b, x, up, z, Blocks.AIR);
					} else if (far < 3.6 && z >= 2 && Math.abs(x) + up <= 4) {
						n.put(b, x, up, z, Blocks.STRIPPED_SPRUCE_WOOD);
					} else if (far < 3.6 || spine) {
						n.put(b, x, up, z, Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
					}
				}
			}
		}
		for (int z = 2; z <= 3; z++) {
			n.put(b, 0, 1, z, Blocks.AIR);
			n.put(b, 0, 2, z, Blocks.AIR);
		}
		n.put(b, 0, 2, -3, Blocks.GLASS);
		n.put(b, 0, 3, 0, Nook.hanging());
		n.thing(b, 0, 1, -2, "rust_armchair");
		n.thing(b, -2, 1, 0, "stump_table");
		n.thing(b, -1, 1, -1, "book_pile");
		n.thing(b, 2, 1, 0, "log_pile");
		n.thing(b, 1, 1, -1, "candle_dish");
	}

	/** A bell, mouth down. */
	static void bell(final Nook n, final Blueprint b) {
		disc(n, b, 0, WIDE, BAND);
		disc(n, b, 0, SMALL, Blocks.BIRCH_PLANKS);
		ring(n, b, 1, ROUND, SMALL, VERDIGRIS);
		ring(n, b, 2, ROUND, SMALL, BAND);
		ring(n, b, 3, ROUND, SMALL, VERDIGRIS);
		ring(n, b, 4, 8, TINY, VERDIGRIS);
		disc(n, b, 5, SMALL, VERDIGRIS);
		disc(n, b, 6, TINY, BAND);
		n.put(b, 0, 7, 0, VERDIGRIS);
		door(n, b);
		windows(n, b);
		n.put(b, 0, 4, 0, Nook.hanging());
		n.thing(b, 0, 1, -2, "indigo_cushion");
		n.thing(b, -2, 1, 0, "writing_desk");
		n.thing(b, -2, 1, -1, "music_box");
		n.thing(b, 2, 1, 0, "brass_clock");
		n.thing(b, 2, 1, -1, "paper_lamp");
		n.thing(b, 0, 1, 0, "rug_bell");
	}

	/** Reeds on long legs, over the edge of the water. */
	static void stilts(final Nook n, final Blueprint b) {
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				int edge = Math.max(Math.abs(x), Math.abs(z));
				for (int up = 1; up <= 7; up++) {
					n.put(b, x, up, z, Blocks.AIR);
				}
				if (edge <= 2) {
					n.put(b, x, 0, z, Blocks.BAMBOO_MOSAIC);
				}
				if (edge == 2 && z < 2) {
					n.put(b, x, 1, z, Blocks.BAMBOO_BLOCK);
					n.put(b, x, 2, z, z == 0 || x == 0 ? Blocks.AIR : Blocks.BAMBOO_BLOCK);
					n.put(b, x, 3, z, Blocks.BAMBOO_BLOCK);
				}
				n.put(b, x, 4, z, Blocks.HAY_BLOCK);
				if (edge <= 2) {
					n.put(b, x, 5, z, Blocks.HAY_BLOCK);
				}
				if (edge <= 1) {
					n.put(b, x, 6, z, Blocks.HAY_BLOCK);
				}
			}
		}
		for (int x : new int[] {-2, 2}) {
			for (int z : new int[] {-2, 2}) {
				BlockPos post = n.at(x, 0, z);
				for (int down = 1; post.getY() - down > ValleyShape.ground(post.getX(), post.getZ()); down++) {
					boolean wet = post.getY() - down <= ValleyShape.WATER;
					n.put(b, x, -down, z, wet ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_FENCE);
				}
			}
			for (int up = 1; up <= 3; up++) {
				n.put(b, x, up, 2, Blocks.BAMBOO_FENCE);
			}
		}
		for (int step = 0; step < 4; step++) {
			BlockPos at = n.at(0, -step, 3 + step);
			if (at.getY() > ValleyShape.ground(at.getX(), at.getZ())) {
				n.put(b, 0, -step, 3 + step, Blocks.BAMBOO_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
			}
		}
		n.put(b, 0, 3, 0, Nook.hanging());
		n.thing(b, 0, 1, -1, "reed_mat");
		n.thing(b, -1, 1, -1, "fish_bowl");
		n.thing(b, 1, 1, -1, "bark_stool");
		n.thing(b, 1, 1, 1, "driftwood_bench");
	}
}
