package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * A pot with the tea maker: a leaf, some water, some patience. There is no wrong cup. Everybody in the valley has one
 * that tastes of something to them, and the tea maker takes it over when one happens to make it.
 */
public final class Brewing {
	public static final int LEAVES = 4;
	private static final int CUPS = LEAVES * 9;
	/** Whose cup is which: leaf, water, patience, in the guests' own order. */
	private static final int[] FAVOURITES = {cup(0, 2, 2), cup(2, 1, 2), cup(0, 1, 0), cup(2, 2, 0), cup(1, 2, 0), cup(3, 1, 1), cup(3, 0, 2), cup(2, 0, 1), cup(1, 1, 1)};

	private Brewing() {
	}

	private static int cup(final int leaf, final int water, final int patience) {
		return leaf * 9 + water * 3 + patience;
	}

	/** The cup is poured. */
	static void brewed(final ServerPlayer player, final GuestEntity maker, final int cup) {
		if (cup < 0 || cup >= CUPS) {
			return;
		}
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("talk.woodland.brew.cup", leaf(cup), water(cup), patience(cup)));
		int today = Almanac.day(player.level()) + 1;
		if (Valley.of(player).count("brewday") != today) {
			Valley.change(player, l -> l.with("brewday", today));
			Errands.befriend(player, maker.kind(), 2);
			Story.give(player, new ItemStack(WoodlandItems.TEAS.get(cup / 9)));
			lines.add(Component.translatable("talk.woodland.brew.take", leaf(cup)));
		}
		GuestKind whose = null;
		for (GuestKind kind : GuestKind.values()) {
			if (FAVOURITES[kind.ordinal()] == cup) {
				whose = kind;
			}
		}
		if (whose != null && whose.here(Valley.of(player.level())) && !Valley.of(player).has("cup/" + whose.id())) {
			GuestKind found = whose;
			Valley.change(player, l -> l.with("cup/" + found.id()));
			Errands.befriend(player, found, 4);
			lines.add(Component.translatable("talk.woodland.brew.whose", name(found)));
			lines.add(Component.translatable("talk.woodland.brew." + found.id()));
			if (Valley.of(player).many("cup/") == GuestKind.values().length) {
				Story.give(player, new ItemStack(WoodlandItems.MEDALS.get("medal_tea")));
				lines.add(Component.translatable("talk.woodland.brew.all"));
			}
		} else {
			hint(player, lines);
		}
		Errands.say(player, maker, lines);
	}

	/** Lets slip a little about somebody whose cup has not been found yet. */
	private static void hint(final ServerPlayer player, final List<Component> lines) {
		List<GuestKind> left = Arrays.stream(GuestKind.values()).filter(k -> k.here(Valley.of(player.level())) && !Valley.of(player).has("cup/" + k.id())).toList();
		if (!left.isEmpty()) {
			GuestKind kind = left.get(player.getRandom().nextInt(left.size()));
			int cup = FAVOURITES[kind.ordinal()];
			Component about = switch (player.getRandom().nextInt(3)) {
				case 0 -> leaf(cup);
				case 1 -> water(cup);
				default -> patience(cup);
			};
			lines.add(Component.translatable("talk.woodland.brew.hint", name(kind), about));
		}
	}

	private static Component name(final GuestKind kind) {
		return Component.translatable("guest.woodland." + kind.id());
	}

	private static Component leaf(final int cup) {
		return Component.translatable("brew.woodland.leaf." + cup / 9);
	}

	private static Component water(final int cup) {
		return Component.translatable("brew.woodland.water." + cup / 3 % 3);
	}

	private static Component patience(final int cup) {
		return Component.translatable("brew.woodland.patience." + cup % 3);
	}
}
