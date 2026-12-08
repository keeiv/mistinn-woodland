package life.shizune.woodland.item;

import life.shizune.woodland.nature.Casting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** A reed rod: one use throws the line, the next draws it in. It never breaks. */
public final class ReedRodItem extends Item {
	public ReedRodItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (player instanceof ServerPlayer angler) {
			Casting.use(angler);
		}
		return InteractionResult.SUCCESS;
	}

	public static boolean holds(final Player player) {
		return player.getMainHandItem().getItem() instanceof ReedRodItem || player.getOffhandItem().getItem() instanceof ReedRodItem;
	}
}
