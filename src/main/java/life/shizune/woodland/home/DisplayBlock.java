package life.shizune.woodland.home;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A stand for one thing of any kind: hold it and touch the stand, and take it back with an empty hand. */
public final class DisplayBlock extends HomeBlock implements EntityBlock {
	/** How high over the floor the thing floats, in sixteenths. */
	public final int rest;

	public DisplayBlock(final Properties properties, final int width, final int height, final int rest) {
		super(properties, width, height);
		this.rest = rest;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new DisplayEntity(pos, state);
	}

	@Override
	protected InteractionResult useItemOn(final ItemStack held, final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand,
		final BlockHitResult hit) {
		if (held.isEmpty() || !(level.getBlockEntity(pos) instanceof DisplayEntity display) || !display.shown().isEmpty()) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!level.isClientSide()) {
			display.show(held.consumeAndReturn(1, player));
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.7F, 1.0F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof DisplayEntity display) || display.shown().isEmpty()) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel) {
			ItemStack back = display.show(ItemStack.EMPTY);
			if (!player.getInventory().add(back)) {
				popResource(level, pos, back);
			}
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.7F, 1.0F);
		}
		return InteractionResult.SUCCESS;
	}
}
