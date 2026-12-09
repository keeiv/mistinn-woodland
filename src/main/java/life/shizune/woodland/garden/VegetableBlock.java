package life.shizune.woodland.garden;

import life.shizune.woodland.registry.WoodlandItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Something to eat that grows in any earth, at any time of year. It never dies, and bears again after it is picked. */
public final class VegetableBlock extends VegetationBlock {
	public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
	public static final int RIPE = 3;
	/** Out of how many chances it grows a little when dry: about half an hour from one picking to the next, half that when watered. */
	private static final int SLOW = 14;
	private static final VoxelShape[] SHAPES = Block.boxes(RIPE, age -> Block.column(12.0, 0.0, 5 + age * 3));

	private final String crop;

	public VegetableBlock(final Properties properties, final String crop) {
		super(properties);
		this.crop = crop;
		this.registerDefaultState(this.stateDefinition.any().setValue(AGE, 0).setValue(FlowerBlock.WATERED, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AGE, FlowerBlock.WATERED);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPES[state.getValue(AGE)];
	}

	@Override
	protected boolean isRandomlyTicking(final BlockState state) {
		return state.getValue(AGE) < RIPE;
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		boolean watered = state.getValue(FlowerBlock.WATERED) || level.isRainingAt(pos.above());
		if (random.nextInt(watered ? SLOW / 2 : SLOW) == 0) {
			level.setBlockAndUpdate(pos, state.setValue(AGE, state.getValue(AGE) + 1).setValue(FlowerBlock.WATERED, watered && random.nextBoolean()));
		}
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!(level instanceof ServerLevel)) {
			return InteractionResult.SUCCESS;
		}
		if (state.getValue(AGE) < RIPE) {
			player.sendOverlayMessage(Component.translatable("message.woodland.ripe"));
			return InteractionResult.SUCCESS;
		}
		popResource(level, pos, new ItemStack(WoodlandItems.CROPS.get(this.crop), 2 + level.getRandom().nextInt(2)));
		if (level.getRandom().nextInt(3) == 0) {
			popResource(level, pos, new ItemStack(this));
		}
		level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.getRandom().nextFloat() * 0.4F);
		level.setBlockAndUpdate(pos, state.setValue(AGE, 1).setValue(FlowerBlock.WATERED, false));
		return InteractionResult.SUCCESS;
	}
}
