package life.shizune.woodland.block;

import life.shizune.woodland.guest.Errands;
import life.shizune.woodland.home.HomeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The carpenter's bench: opens the list of what can be made. */
public final class WorkbenchBlock extends HomeBlock {
	public WorkbenchBlock(final Properties properties) {
		super(properties, 16, 15);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (player instanceof ServerPlayer guest) {
			Errands.openBench(guest);
		}
		return InteractionResult.SUCCESS;
	}
}
