package life.shizune.woodland.home;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Something to sit on. */
public final class SeatBlock extends HomeBlock {
	private final int seat;

	public SeatBlock(final Properties properties, final int width, final int height, final int seat) {
		super(properties, width, height);
		this.seat = seat;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (player.isSecondaryUseActive() || player.isPassenger()) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			SeatEntity.sit(server, pos, this.seat / 16.0, state.getValue(FACING).toYRot(), player);
		}
		return InteractionResult.SUCCESS;
	}
}
