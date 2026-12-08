package life.shizune.woodland.block;

import java.util.List;
import life.shizune.woodland.home.HomeBlock;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Rim;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** One of the stones that mark the valley's rim. Each has something else cut into it. */
public final class BoundaryBlock extends HomeBlock {
	public BoundaryBlock(final Properties properties) {
		super(properties, 12, 16);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (player instanceof ServerPlayer reader) {
			int stone = Rim.stone(pos);
			Valley.change(reader, l -> l.with("stone/" + stone));
			Show.to(reader, Show.TALE, "", List.of(Component.translatable("boundary.woodland." + stone)));
		}
		return InteractionResult.SUCCESS;
	}
}
