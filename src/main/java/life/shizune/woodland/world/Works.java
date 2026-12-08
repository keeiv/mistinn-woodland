package life.shizune.woodland.world;

import life.shizune.woodland.registry.WoodlandBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;

/** The plans of what the valley builds together. */
public final class Works {
	public static final Blueprint BRIDGE = bridge();
	public static final Blueprint LAMPS = lamps();
	public static final Blueprint BOWER = bower();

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
			b.set(spot[0], y + 3, spot[1], WoodlandBlocks.MOSS_LANTERN);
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
				b.set(x, y + 4, 12, WoodlandBlocks.WIND_CHIME);
			}
			b.set(x, y + 6, 12, Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
		}
		return b.done();
	}
}
