package life.shizune.woodland.home;

import life.shizune.woodland.guest.Errands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A tea stove. It is always warm; pressing it shows what can be cooked. */
public final class StoveBlock extends HomeBlock {
	public StoveBlock(final Properties properties, final int width, final int height) {
		super(properties, width, height);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (player instanceof ServerPlayer cook) {
			Errands.openStove(cook);
		}
		return InteractionResult.SUCCESS;
	}
}
