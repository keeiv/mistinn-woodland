package life.shizune.woodland.item;

import java.util.ArrayList;
import java.util.List;
import life.shizune.woodland.guest.Story;
import life.shizune.woodland.home.HomeBlock;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.registry.WoodlandSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Something wrapped in fern paper. It holds furniture, a hat, or something for the back. */
public final class PresentItem extends Item {
	public PresentItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (player instanceof ServerPlayer opener) {
			opener.getItemInHand(hand).consume(1, opener);
			RandomSource random = opener.getRandom();
			List<Item> could = new ArrayList<>();
			switch (random.nextInt(3)) {
				case 0 -> could.addAll(WoodlandItems.HATS.values());
				case 1 -> could.addAll(WoodlandItems.BACKS.values());
				default -> Furniture.all().stream().filter(b -> b instanceof HomeBlock && b != Furniture.of("great_shadow_lamp")).map(Block::asItem).forEach(could::add);
			}
			// rather something they are not carrying already
			List<Item> fresh = could.stream().filter(i -> opener.getInventory().countItem(i) == 0).toList();
			List<Item> from = fresh.isEmpty() ? could : fresh;
			ItemStack inside = new ItemStack(from.get(random.nextInt(from.size())));
			level.playSound(null, opener.blockPosition(), WoodlandSounds.PAGE, SoundSource.PLAYERS, 0.8F, 1.3F);
			opener.sendSystemMessage(Component.translatable("message.woodland.present", inside.getHoverName()), true);
			Story.give(opener, inside);
		}
		return InteractionResult.SUCCESS;
	}
}
