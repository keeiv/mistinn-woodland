package life.shizune.woodland.home;

import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A piece of the cottage's wall with paper on the sides that look into a room, and the wall itself on the others. */
public final class PaperedBlock extends Block {
	private static final Map<Direction, BooleanProperty> SIDES = PipeBlock.PROPERTY_BY_DIRECTION;

	public PaperedBlock(final Properties properties) {
		super(properties);
		BlockState bare = this.stateDefinition.any();
		for (Direction side : Direction.Plane.HORIZONTAL) {
			bare = bare.setValue(SIDES.get(side), false);
		}
		this.registerDefaultState(bare);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		Direction.Plane.HORIZONTAL.forEach(side -> builder.add(SIDES.get(side)));
	}

	/** The wall with paper on these sides. */
	public BlockState with(final Iterable<Direction> sides) {
		BlockState papered = this.defaultBlockState();
		for (Direction side : sides) {
			papered = papered.setValue(SIDES.get(side), true);
		}
		return papered;
	}
}
