package life.shizune.woodland.item;

import java.util.List;
import life.shizune.woodland.guest.Goods;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A bottle the stream brought. The paper in it has a line from somebody far away on one side, and on the other how to
 * make something.
 */
public final class BottleItem extends Item {
	private static final int LINES = 12;
	private static final int CHESTNUTS = 40;

	public BottleItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (player instanceof ServerPlayer reader) {
			reader.getItemInHand(hand).consume(1, reader);
			Ledger person = Valley.of(reader);
			int read = person.count("bottles") + 1;
			Valley.change(reader, l -> l.with("bottles", read));
			Goods.Recipe recipe = Goods.unknown(person, reader.getRandom());
			Component back;
			if (recipe == null) {
				Valley.pay(reader, CHESTNUTS);
				back = Component.translatable("message.woodland.bottle.known", CHESTNUTS);
			} else {
				Valley.change(reader, l -> l.with("recipe/" + Goods.id(recipe.result())));
				back = Component.translatable("message.woodland.bottle.learned", new ItemStack(recipe.result()).getHoverName());
			}
			level.playSound(null, reader.blockPosition(), WoodlandSounds.PAGE, SoundSource.PLAYERS, 0.8F, 0.9F);
			Show.to(reader, Show.TALE, "", List.of(Component.translatable("bottle.woodland." + ((read - 1) % LINES + 1)), back));
		}
		return InteractionResult.SUCCESS;
	}
}
