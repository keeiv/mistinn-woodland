package life.shizune.woodland.home;

import java.util.List;
import java.util.Properties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A thing made for a home: it faces whoever sets it down, and takes up as much room as it looks. */
public class HomeBlock extends HorizontalDirectionalBlock {
	public static final EnumProperty<Paint> PAINT = EnumProperty.create("paint", Paint.class);

	private final VoxelShape shape;

	public HomeBlock(final Properties properties, final int width, final int height) {
		super(properties);
		int side = (16 - width) / 2;
		this.shape = Block.box(side, 0, side, 16 - side, height, 16 - side);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, PAINT);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	/** Paint stays on a thing that is picked up. */
	private ItemStack painted(final BlockState state, final ItemStack stack) {
		if (state.getValue(PAINT) != Paint.PLAIN && stack.is(this.asItem())) {
			stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(PAINT, state));
		}
		return stack;
	}

	@Override
	protected List<ItemStack> getDrops(final BlockState state, final LootParams.Builder params) {
		List<ItemStack> drops = super.getDrops(state, params);
		drops.forEach(stack -> this.painted(state, stack));
		return drops;
	}

	@Override
	protected ItemStack getCloneItemStack(final LevelReader level, final BlockPos pos, final BlockState state, final boolean includeData) {
		return this.painted(state, super.getCloneItemStack(level, pos, state, includeData));
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return this.shape;
	}
}
