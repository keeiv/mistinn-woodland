package life.shizune.woodland.home;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Something flat for a wall. It faces away from the wall it is put on. */
public final class HungBlock extends HomeBlock {
	public HungBlock(final Properties properties) {
		super(properties, 16, 16);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		Direction side = context.getClickedFace();
		return this.defaultBlockState().setValue(FACING, side.getAxis().isHorizontal() ? side : context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return switch (state.getValue(FACING)) {
			case SOUTH -> Block.box(0, 0, 0, 16, 16, 1);
			case EAST -> Block.box(0, 0, 0, 1, 16, 16);
			case WEST -> Block.box(15, 0, 0, 16, 16, 16);
			default -> Block.box(0, 0, 15, 16, 16, 16);
		};
	}

	@Override
	protected VoxelShape getCollisionShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return Shapes.empty();
	}
}
