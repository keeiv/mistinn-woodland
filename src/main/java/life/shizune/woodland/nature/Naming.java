package life.shizune.woodland.nature;

import java.util.List;
import life.shizune.woodland.guest.Contest;
import life.shizune.woodland.guest.Story;
import life.shizune.woodland.item.SpeciesItem;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Giving a word back. Somebody brings a thing nobody can name, it is written down, and it is let go; and from that
 * moment everybody can say it again, the valley has more of it, and the bell may carry further.
 */
public final class Naming {
	/** How many come out to be looked at when their word is back. */
	private static final int WELCOME = 4;

	private Naming() {
	}

	public static boolean unnamed(final Level level, final Species species) {
		return !Valley.of(level).has("name/" + species.id());
	}

	/** Something goes into somebody's pouch. */
	static void caught(final ServerPlayer player, final ItemStack stack, final @Nullable Species species) {
		Component name = stack.getHoverName();
		if (species != null) {
			Valley.change(player, l -> l.with("met/" + species.id()));
			player.sendSystemMessage(Component.translatable(unnamed(player.level(), species) ? "message.woodland.caught.unnamed" : "message.woodland.caught", name), true);
			Contest.caught(player, species);
		}
		if (stack.is(WoodlandItems.DRIFT_BOTTLE)) {
			Valley.change(player, l -> l.with("bottleday", Almanac.day(player.level()) + 1));
			player.sendSystemMessage(Component.translatable("message.woodland.bottle.found"), true);
		}
		if (!player.getInventory().add(stack)) {
			player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}

	/** Writes one of these down at the desk, if its word is still missing. */
	public static void write(final ServerPlayer writer, final ItemStack stack, final BlockPos desk) {
		if (!(stack.getItem() instanceof SpeciesItem item)) {
			return;
		}
		Species species = item.species();
		ServerLevel level = writer.level();
		if (!unnamed(level, species)) {
			writer.sendSystemMessage(Component.translatable("message.woodland.desk.known", stack.getHoverName()), true);
			return;
		}
		ItemStack shown = stack.copyWithCount(1);
		stack.shrink(1);
		Valley.change(level.getServer(), l -> l.with("name/" + species.id()).with("lastname", List.copyOf(Species.all()).indexOf(species) + 1));
		Valley.pay(writer, species.price());
		level.playSound(null, desk, WoodlandSounds.PAGE, SoundSource.BLOCKS, 1.0F, 1.0F);
		level.playSound(null, desk, WoodlandSounds.WORD, SoundSource.BLOCKS, 1.0F, 1.0F);
		level.sendParticles(ParticleTypes.END_ROD, desk.getX() + 0.5, desk.getY() + 1.1, desk.getZ() + 0.5, 24, 0.3, 0.3, 0.3, 0.03);
		Show.all(level.getServer(), Show.WORD, species.id(), List.of(writer.getDisplayName()));
		Nature.welcome(level, species, shown, writer, WELCOME);
		Story.wordReturned(writer, species);
	}
}
