package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.List;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What the fog broke and gives back in pieces. Here and there the earth lies loose; a few presses of the hand and a
 * shard comes up. Enough of them, and the tea maker puts them together over the fire, with gold where the cracks were.
 * It is always something one does not have yet, as long as there is such a thing.
 */
public final class Mending {
	/** Everything that can be whole again. */
	public static final List<String> THINGS = List.of("wave_bowl", "plum_jar", "crane_ewer", "moon_plate", "mist_censer", "bellflower_vase", "roof_beast", "ink_stone", "tea_caddy",
		"clay_bell", "bird_whistle", "foot_warmer");
	/** Shards to one thing. */
	public static final int SHARDS = 4;
	/** How many a day come up for somebody. */
	private static final int A_DAY = 5;
	private static final int MANY = 64;

	private Mending() {
	}

	private static int dug(final Player player) {
		int count = Valley.of(player).count("dug");
		return count / MANY == Almanac.day(player.level()) + 1 ? count % MANY : 0;
	}

	/** Whether there is more in the ground for somebody today. */
	public static boolean more(final Player player) {
		return Valley.of(player.level()).has(Valley.RUNG) && dug(player) < A_DAY;
	}

	/** A patch of loose earth has been opened. */
	public static void dig(final ServerPlayer player) {
		int now = dug(player) + 1;
		boolean first = Valley.of(player).count("shards") == 0;
		Valley.change(player, l -> l.with("dug", (Almanac.day(player.level()) + 1) * MANY + now).with("shards", l.count("shards") + 1));
		Story.give(player, new ItemStack(WoodlandItems.SHARD));
		player.sendSystemMessage(Component.translatable(first ? "message.woodland.shard.first" : now == A_DAY ? "message.woodland.shard.last" : "message.woodland.shard"), true);
	}

	/** Whether somebody has enough with them. */
	static boolean could(final Player player) {
		return player.getInventory().countItem(WoodlandItems.SHARD) >= SHARDS;
	}

	static void mend(final ServerPlayer player, final GuestEntity kettle) {
		if (kettle.kind() != GuestKind.KETTLE || !could(player)) {
			return;
		}
		Ledger person = Valley.of(player);
		List<String> left = THINGS.stream().filter(t -> !person.has("mended/" + t)).toList();
		List<String> from = left.isEmpty() ? THINGS : left;
		String thing = from.get(player.getRandom().nextInt(from.size()));
		player.getInventory().clearOrCountMatchingItems(s -> s.is(WoodlandItems.SHARD), false, SHARDS, player.inventoryMenu.getCraftSlots());
		Valley.change(player, l -> l.with("mended/" + thing));
		Errands.befriend(player, GuestKind.KETTLE, 1);
		Story.give(player, new ItemStack(Furniture.of(thing)));
		ServerLevel level = player.level();
		level.playSound(null, kettle.blockPosition(), SoundEvents.DECORATED_POT_PLACE, SoundSource.NEUTRAL, 1.0F, 1.2F);
		level.sendParticles(ParticleTypes.WAX_ON, kettle.getX(), kettle.getY() + 1.0, kettle.getZ(), 14, 0.4, 0.4, 0.4, 0.5);
		List<Component> lines = new ArrayList<>(List.of(Component.translatable("talk.woodland.mend." + (1 + player.getRandom().nextInt(3)), Furniture.of(thing).getName()),
			Component.translatable("talk.woodland.mended." + thing)));
		if (left.size() == 1) {
			lines.add(Component.translatable("talk.woodland.mend.all"));
		}
		Errands.say(player, kettle, lines);
	}
}
