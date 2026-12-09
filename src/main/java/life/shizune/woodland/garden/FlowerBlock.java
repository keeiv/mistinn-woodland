package life.shizune.woodland.garden;

import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A flower of the valley. It never wilts. Once watered, by a can or by the rain, it sets a bud beside itself after a
 * while, and what colour that opens in depends on who is standing next to it.
 */
public final class FlowerBlock extends VegetationBlock {
	public static final BooleanProperty BUD = BooleanProperty.create("bud");
	public static final BooleanProperty WATERED = BooleanProperty.create("watered");
	private static final VoxelShape SHAPE = Block.column(8.0, 0.0, 13.0);
	/** Flowers within two steps past which no more come up. */
	private static final int CROWD = 9;
	/** Out of how many chances a watered one sets its bud: a quarter of an hour or so. */
	private static final int SLOW = 12;

	private final String kind;
	private final Hue hue;

	public FlowerBlock(final Properties properties, final String kind, final Hue hue) {
		super(properties);
		this.kind = kind;
		this.hue = hue;
		this.registerDefaultState(this.stateDefinition.any().setValue(BUD, false).setValue(WATERED, false));
	}

	public Hue hue() {
		return this.hue;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BUD, WATERED);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (state.getValue(BUD)) {
			if (random.nextBoolean()) {
				level.setBlockAndUpdate(pos, state.setValue(BUD, false));
			}
		} else if (!state.getValue(WATERED)) {
			if (level.isRainingAt(pos.above())) {
				level.setBlockAndUpdate(pos, state.setValue(WATERED, true));
			}
		} else if (random.nextInt(SLOW) == 0) {
			this.breed(level, pos, random);
			level.setBlockAndUpdate(pos, state.setValue(WATERED, false));
		}
	}

	/** Sets a bud beside this flower, if there is room; returns whether it did. */
	public boolean breed(final ServerLevel level, final BlockPos pos, final RandomSource random) {
		long near = BlockPos.betweenClosedStream(pos.offset(-2, -1, -2), pos.offset(2, 1, 2)).filter(p -> level.getBlockState(p).getBlock() instanceof FlowerBlock).count();
		List<BlockPos> free = new ArrayList<>();
		List<Hue> beside = new ArrayList<>();
		for (BlockPos at : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
			BlockState there = level.getBlockState(at);
			if (there.getBlock() instanceof FlowerBlock other && !at.equals(pos) && other.kind.equals(this.kind) && !there.getValue(BUD)) {
				beside.add(other.hue);
			} else if ((there.isAir() || there.is(Blocks.SNOW)) && this.defaultBlockState().canSurvive(level, at)) {
				free.add(at.immutable());
			}
		}
		if (free.isEmpty() || near > CROWD) {
			return false;
		}
		BlockPos at = free.get(random.nextInt(free.size()));
		Hue next = Hue.between(this.hue, beside.isEmpty() ? this.hue : beside.get(random.nextInt(beside.size())), random);
		level.setBlockAndUpdate(at, Plants.flower(next, this.kind).defaultBlockState().setValue(BUD, true));
		Keepsafe.mark(level, at, true);
		return true;
	}
}
