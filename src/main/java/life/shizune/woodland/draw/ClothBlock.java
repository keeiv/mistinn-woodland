package life.shizune.woodland.draw;

import life.shizune.woodland.home.HomeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 繪布: lies on a floor or hangs on a wall, and joins up with others beside it. */
public final class ClothBlock extends HomeBlock implements EntityBlock {
	public static final BooleanProperty HUNG = BooleanProperty.create("hung");
	private static final VoxelShape FLAT = Block.box(0, 0, 0, 16, 0.5, 16);

	public ClothBlock(final Properties properties) {
		super(properties, 16, 1);
		this.registerDefaultState(this.defaultBlockState().setValue(HUNG, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(HUNG);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		Direction side = context.getClickedFace();
		BlockState state = super.getStateForPlacement(context);
		return side.getAxis().isHorizontal() ? state.setValue(HUNG, true).setValue(FACING, side) : state;
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		if (!state.getValue(HUNG)) {
			return FLAT;
		}
		return switch (state.getValue(FACING)) {
			case SOUTH -> Block.box(0, 0, 0, 16, 16, 0.5);
			case EAST -> Block.box(0, 0, 0, 0.5, 16, 16);
			case WEST -> Block.box(15.5, 0, 0, 16, 16, 16);
			default -> Block.box(0, 0, 15.5, 16, 16, 16);
		};
	}

	@Override
	protected VoxelShape getCollisionShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new ClothEntity(pos, state);
	}
}
