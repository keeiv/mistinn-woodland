package life.shizune.woodland.block;

import java.util.List;
import life.shizune.woodland.home.HomeBlock;
import life.shizune.woodland.net.Show;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 筏鈴: hangs on every raft, at home and out in the fog. Touched, it asks where to. */
public final class LandingBlock extends HomeBlock {
	public LandingBlock(final Properties properties) {
		super(properties, 6, 16);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (player instanceof ServerPlayer traveller) {
			level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 0.35F, 1.7F);
			Show.to(traveller, Show.ISLES, "", List.of());
		}
		return InteractionResult.SUCCESS;
	}
}
