package life.shizune.woodland.garden;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import life.shizune.woodland.registry.Plants;
import life.shizune.woodland.world.Keepsafe;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Ten chestnuts that were put to bed together. They come up as one small tree once there is room over them. */
public final class SproutBlock extends VegetationBlock {
	private static final VoxelShape SHAPE = Block.column(10.0, 0.0, 12.0);
	private static final int TRUNK = 4;
	private static final int NUTS = 7;

	public SproutBlock(final Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (random.nextInt(4) == 0) {
			grow(level, pos, random);
		}
	}

	/** How far the crown reaches at each height over the ground; nothing under the second. */
	private static int reach(final int up) {
		return up == 2 ? 1 : up == 3 ? 2 : up == TRUNK ? 1 : 0;
	}

	/** Makes the tree, unless something is in its way. */
	public static boolean grow(final ServerLevel level, final BlockPos pos, final RandomSource random) {
		for (int up = 1; up <= TRUNK; up++) {
			if (!level.getBlockState(pos.above(up)).canBeReplaced()) {
				return false;
			}
		}
		List<BlockPos> crown = new ArrayList<>();
		for (BlockPos at : BlockPos.betweenClosed(pos.offset(-1, 2, -1), pos.offset(1, TRUNK, 1))) {
			int up = at.getY() - pos.getY();
			int out = Math.abs(at.getX() - pos.getX()) + Math.abs(at.getZ() - pos.getZ());
			if (out <= reach(up) && (out > 0 || up == TRUNK) && level.getBlockState(at).canBeReplaced()) {
				crown.add(at.immutable());
			}
		}
		for (int up = 0; up < TRUNK; up++) {
			put(level, pos.above(up), Blocks.OAK_LOG.defaultBlockState());
		}
		Collections.shuffle(crown, new Random(random.nextLong()));
		for (int i = 0; i < crown.size(); i++) {
			put(level, crown.get(i), Plants.BURR_LEAVES.defaultBlockState().setValue(BurrLeavesBlock.NUTS, i < NUTS ? 2 : 0));
		}
		return true;
	}

	private static void put(final ServerLevel level, final BlockPos pos, final BlockState state) {
		level.setBlockAndUpdate(pos, state);
		Keepsafe.mark(level, pos, true);
	}
}
