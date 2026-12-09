package life.shizune.woodland.block;

import java.util.List;
import life.shizune.woodland.guest.BellTune;
import life.shizune.woodland.guest.Story;
import life.shizune.woodland.home.HomeBlock;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** The bell. Without its heart it makes no sound; with it, it calls whatever its ringer calls for. */
public final class VerdigrisBellBlock extends HomeBlock {
	/** Whether the bell's heart hangs in it. */
	public static final BooleanProperty HEART = BooleanProperty.create("heart");

	public VerdigrisBellBlock(final Properties properties) {
		super(properties, 14, 16);
		this.registerDefaultState(this.defaultBlockState().setValue(HEART, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(HEART);
	}

	@Override
	protected InteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player,
		final InteractionHand hand, final BlockHitResult hit) {
		if (state.getValue(HEART) && stack.is(WoodlandItems.BELL_SCORE)) {
			if (player instanceof ServerPlayer writer) {
				Show.to(writer, Show.BELLTUNE, BellTune.of(Valley.of(level)), List.of());
			}
			return InteractionResult.SUCCESS;
		}
		if (state.getValue(HEART) || !stack.is(WoodlandItems.BELL_HEART)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (player instanceof ServerPlayer keeper) {
			stack.shrink(1);
			Story.hang(keeper, pos, state);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (player instanceof ServerPlayer keeper) {
			Story.ring(keeper, pos, state);
		}
		return InteractionResult.SUCCESS;
	}
}
