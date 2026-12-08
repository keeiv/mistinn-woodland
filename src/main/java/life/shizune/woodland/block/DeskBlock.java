package life.shizune.woodland.block;

import life.shizune.woodland.home.HomeBlock;
import life.shizune.woodland.item.SpeciesItem;
import life.shizune.woodland.nature.Naming;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The desk in the House of Names. Bring it something nobody can name, and the word is written down. */
public final class DeskBlock extends HomeBlock {
	public DeskBlock(final Properties properties) {
		super(properties, 16, 13);
	}

	@Override
	protected InteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player,
		final InteractionHand hand, final BlockHitResult hit) {
		if (!(stack.getItem() instanceof SpeciesItem)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (player instanceof ServerPlayer writer) {
			Naming.write(writer, stack, pos);
		}
		return InteractionResult.SUCCESS;
	}

	/** An empty hand writes down the first unnamed thing in the pouch, so nobody has to dig for it. */
	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (player instanceof ServerPlayer writer) {
			for (ItemStack stack : writer.getInventory().getNonEquipmentItems()) {
				if (stack.getItem() instanceof SpeciesItem item && Naming.unnamed(writer.level(), item.species())) {
					Naming.write(writer, stack, pos);
					return InteractionResult.SUCCESS;
				}
			}
			writer.sendSystemMessage(Component.translatable("message.woodland.desk.empty"), true);
		}
		return InteractionResult.SUCCESS;
	}
}
