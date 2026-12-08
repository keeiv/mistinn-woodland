package life.shizune.woodland.block;

import life.shizune.woodland.guest.Post;
import life.shizune.woodland.home.HomeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** The letterbox before the cottage. Its flag is up while there is a letter for anybody who is here. */
public final class MailboxBlock extends HomeBlock {
	public static final BooleanProperty FULL = BooleanProperty.create("full");

	public MailboxBlock(final Properties properties) {
		super(properties, 10, 16);
		this.registerDefaultState(this.defaultBlockState().setValue(FULL, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FULL);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (player instanceof ServerPlayer reader) {
			Post.open(reader);
		}
		return InteractionResult.SUCCESS;
	}
}
