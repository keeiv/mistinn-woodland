package life.shizune.woodland.home;

import life.shizune.woodland.garden.FlowerBlock;
import life.shizune.woodland.registry.Furniture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A pebble with its eyes shut. Once it has been rained on, or watered, it takes a few minutes and wakes up as a hum stone. */
public final class HumSeedBlock extends HomeBlock {
	public static final BooleanProperty WATERED = FlowerBlock.WATERED;
	private static final int DREAM = 20 * 60 * 3;

	public HumSeedBlock(final Properties properties) {
		super(properties, 8, 6);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERED, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(WATERED);
	}

	@Override
	protected void onPlace(final BlockState state, final Level level, final BlockPos pos, final BlockState before, final boolean moved) {
		if (!before.is(this) || state.getValue(WATERED)) {
			level.scheduleTick(pos, this, state.getValue(WATERED) ? DREAM : 100);
		}
	}

	@Override
	protected void tick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (!state.getValue(WATERED)) {
			if (level.isRainingAt(pos.above())) {
				level.setBlockAndUpdate(pos, state.setValue(WATERED, true));
			} else {
				level.scheduleTick(pos, this, 100);
			}
			return;
		}
		HumBlock.Part part = HumBlock.Part.values()[random.nextInt(HumBlock.Part.values().length)];
		level.setBlockAndUpdate(pos, Furniture.of(part.id()).defaultBlockState().setValue(FACING, state.getValue(FACING)));
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0.0);
		level.playSound(null, pos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.8F, 1.4F);
	}
}
