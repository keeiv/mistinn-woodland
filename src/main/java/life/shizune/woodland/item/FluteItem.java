package life.shizune.woodland.item;

import java.util.List;
import life.shizune.woodland.net.Show;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** A reed flute with five holes. */
public final class FluteItem extends Item {
	public FluteItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (player instanceof ServerPlayer reader) {
			Show.to(reader, Show.TUNE, "flute", List.of());
		}
		return InteractionResult.SUCCESS;
	}
}
