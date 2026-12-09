package life.shizune.woodland.item;

import life.shizune.woodland.world.Isles;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** 筏牌: whoever holds it up is at the raft, wherever they were. */
public final class RaftTallyItem extends Item {
	public RaftTallyItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (player instanceof ServerPlayer caller) {
			Isles.aboard(caller);
			caller.getCooldowns().addCooldown(caller.getItemInHand(hand), 40);
		}
		return InteractionResult.SUCCESS;
	}
}
