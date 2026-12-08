package life.shizune.woodland.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What has grown up round the clearing in nineteen years: young birches and oaks, bushes, and stones with moss on them.
 * Nothing stands in a path or against a wall, and the middle is left open for people.
 */
final class Growth {
	private static final double OPEN = 13.0;
	private static final double FAR = 44.0;
	/** One in this many spots grows a tree, a bush, a stone. */
	private static final int TREES = 130;
	private static final int BUSHES = 60;
	private static final int STONES = 190;

	private Growth() {
	}

	static void scatter(final Blueprint b) {
		for (int x = (int) -FAR; x <= FAR; x++) {
			for (int z = (int) -FAR; z <= FAR; z++) {
				double far = Math.hypot(x, z);
				int ground = ValleyShape.ground(x, z);
				if (far < OPEN || far > FAR || ground <= ValleyShape.WATER + 1 || Zone.at(x, z) != Zone.CLEARING && Zone.at(x, z) != Zone.MEADOW) {
					continue;
				}
				int dice = dice(x, z);
				if (dice % TREES == 0 && far > OPEN + 4.0 && free(b, x, z, 4)) {
					tree(b, x, ground + 1, z, dice / TREES);
				} else if (dice % BUSHES == 1 && free(b, x, z, 2)) {
					bush(b, x, ground + 1, z, dice / BUSHES);
				} else if (dice % STONES == 2 && free(b, x, z, 2)) {
					b.set(x, ground + 1, z, Blocks.MOSSY_COBBLESTONE);
					b.set(x + 1, ValleyShape.ground(x + 1, z), z, Blocks.MOSS_BLOCK);
				}
			}
		}
	}

	private static int dice(final int x, final int z) {
		int h = x * 734287 + z * 912271 + 19;
		h = (h ^ h >>> 15) * 1103515245;
		return (h ^ h >>> 13) & 0x7FFFFFFF;
	}

	/** Whether nothing has been built within some blocks of a spot. */
	private static boolean free(final Blueprint b, final int x, final int z, final int round) {
		for (int dx = -round; dx <= round; dx++) {
			for (int dz = -round; dz <= round; dz++) {
				int ground = ValleyShape.ground(x + dx, z + dz);
				for (int y = ground; y <= ground + 4; y++) {
					if (b.blocks().containsKey(new BlockPos(x + dx, y, z + dz))) {
						return false;
					}
				}
			}
		}
		return true;
	}

	private static void leaf(final Blueprint b, final int x, final int y, final int z, final Block block) {
		BlockState leaves = block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		if (y > ValleyShape.ground(x, z) && !b.blocks().containsKey(new BlockPos(x, y, z))) {
			b.set(x, y, z, leaves);
		}
	}

	private static void tree(final Blueprint b, final int x, final int y, final int z, final int dice) {
		boolean birch = dice % 3 == 0;
		int tall = 4 + dice % 3 + (birch ? 1 : 0);
		b.box(x, y, z, x, y + tall, z, birch ? Blocks.BIRCH_LOG : Blocks.OAK_LOG);
		Block leaves = birch ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES;
		for (int dy = -2; dy <= 2; dy++) {
			double wide = dy == 2 ? 1.1 : dy == 1 ? 1.8 : dy == -2 ? 1.7 : 2.5;
			for (int dx = -3; dx <= 3; dx++) {
				for (int dz = -3; dz <= 3; dz++) {
					if (Math.hypot(dx, dz) <= wide + 0.5 * ValleyShape.noise((x + dx) * 0.9 + dy, (z + dz) * 0.9)) {
						leaf(b, x + dx, y + tall + dy, z + dz, leaves);
					}
				}
			}
		}
	}

	private static void bush(final Blueprint b, final int x, final int y, final int z, final int dice) {
		Block leaves = dice % 4 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : dice % 4 == 1 ? Blocks.AZALEA_LEAVES : Blocks.OAK_LEAVES;
		leaf(b, x, y, z, leaves);
		leaf(b, x + 1, y, z, leaves);
		leaf(b, x, y, z + (dice % 2 == 0 ? 1 : -1), leaves);
		if (dice % 5 < 2) {
			leaf(b, x, y + 1, z, leaves);
		}
	}
}
