package life.shizune.woodland.nature;

import life.shizune.woodland.registry.WoodlandItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Throwing a line and drawing it in. */
public final class Casting {
	private Casting() {
	}

	public static void use(final ServerPlayer angler) {
		ServerLevel level = angler.level();
		for (FloatEntity out : level.getEntitiesOfClass(FloatEntity.class, angler.getBoundingBox().inflate(32.0), f -> f.owner() == angler)) {
			ShadowEntity fish = out.fish();
			if (fish != null && fish.biting()) {
				Species species = fish.species();
				fish.discard();
				level.playSound(null, out.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.4F, 1.3F);
				Naming.caught(angler, new ItemStack(WoodlandItems.SPECIES.get(species.id())), species);
			} else if (fish != null) {
				angler.sendSystemMessage(Component.translatable("message.woodland.too_early"), true);
			}
			out.discard();
			level.playSound(null, angler.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.5F, 1.0F);
			return;
		}
		level.addFreshEntity(new FloatEntity(angler));
		level.playSound(null, angler.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.4F, 0.8F);
	}
}
