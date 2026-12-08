package life.shizune.woodland.world;

import life.shizune.woodland.home.HomeBlock;
import life.shizune.woodland.registry.WoodlandBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The stones set round the valley where it ends, and the letterbox: what 0.2.0 put on the land. */
public final class Rim {
	/** How many stones there are. */
	public static final int STONES = 10;
	public static final BlockPos MAILBOX = new BlockPos(15, ValleyShape.GROUND + 1, -8);
	private static final int FAR = 175;
	/** How far inside the rim they stand, so that they can be read from this side of the fog. */
	private static final double INSIDE = 3.0;

	private Rim() {
	}

	/** Which stone stands at a spot, counted from one. */
	public static int stone(final BlockPos pos) {
		double turn = Math.atan2(pos.getZ() - Zone.CENTRE_Z, pos.getX() - Zone.CENTRE_X) / Mth.TWO_PI;
		return Math.floorMod((int) Math.round(turn * STONES), STONES) + 1;
	}

	/** Where one of them would stand: on dry land just inside the rim, near its own share of the circle. */
	public static BlockPos spot(final int stone) {
		for (int nudge = 0; nudge < 20; nudge++) {
			double turn = ((stone - 1.0) / STONES + (nudge % 2 == 0 ? nudge : -nudge) * 0.002) * Mth.TWO_PI;
			for (double far = FAR; far > 0.0; far -= 0.5) {
				int x = Mth.floor(Zone.CENTRE_X + Math.cos(turn) * far);
				int z = Mth.floor(Zone.CENTRE_Z + Math.sin(turn) * far);
				if (Zone.outside(x, z, Zone.values().length) < -INSIDE) {
					if (ValleyShape.ground(x, z) > ValleyShape.WATER && ValleyShape.surface(x, z) == ValleyShape.ground(x, z) && ValleyShape.streamDistance(x, z) > 9.0) {
						return new BlockPos(x, ValleyShape.ground(x, z) + 1, z);
					}
					break;
				}
			}
		}
		throw new IllegalStateException("no dry land for stone " + stone);
	}

	/** Sets everything down, leaving alone whatever people have built there. */
	static void build(final ServerLevel level) {
		for (int stone = 1; stone <= STONES; stone++) {
			BlockPos pos = spot(stone);
			Direction inwards = Direction.getApproximateNearest(Zone.CENTRE_X - pos.getX(), 0.0, Zone.CENTRE_Z - pos.getZ());
			set(level, pos, WoodlandBlocks.BOUNDARY_STONE.defaultBlockState().setValue(HomeBlock.FACING, inwards));
		}
		set(level, MAILBOX, WoodlandBlocks.MAILBOX.defaultBlockState().setValue(HomeBlock.FACING, Direction.SOUTH));
	}

	private static void set(final ServerLevel level, final BlockPos pos, final BlockState state) {
		if (!Keepsafe.placed(level, pos)) {
			level.setBlock(pos, state, Block.UPDATE_ALL);
			BlockPos under = pos.below();
			if (!level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)) {
				level.setBlock(under, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
	}
}
