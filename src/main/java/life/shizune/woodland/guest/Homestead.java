package life.shizune.woodland.guest;

import java.util.List;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.House;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Building on to the house. The badger writes it up and the hare builds it at once; it is paid for afterwards, by
 * anybody, in any number of pieces. Nothing is added to what is owed, and nobody asks for it.
 */
public final class Homestead {
	/** What is still owed for the house. */
	public static final String OWED = "house/owed";

	private Homestead() {
	}

	/** Whether the whole house stands there and is paid for: from then on it changes its looks for nothing. */
	public static boolean free(final Ledger valley) {
		return House.stage(valley.count(House.SITE.wanted())) == House.MOST && valley.count(OWED) == 0;
	}

	/** What going from the looks it has to others costs. */
	public static int restyling(final Ledger valley, final int code) {
		int now = valley.count(House.SITE.wanted());
		int changed = 0;
		for (int part = 0; part < House.PARTS.size(); part++) {
			changed += House.choice(now, part) == House.choice(code, part) ? 0 : 1;
		}
		return free(valley) ? 0 : changed * House.RESTYLE;
	}

	static void answer(final ServerPlayer player, final GuestEntity burr, final Ask ask) {
		burr.listen(player);
		switch (ask.what()) {
			case "pay" -> pay(player, burr, ask.many());
			case "build" -> build(player, burr);
			default -> restyle(player, burr, ask.many());
		}
	}

	private static void say(final ServerPlayer player, final GuestEntity burr, final String line, final Object... with) {
		Errands.say(player, burr, List.of(Component.translatable("talk.woodland.house." + line, with)));
	}

	private static void pay(final ServerPlayer player, final GuestEntity burr, final int asked) {
		MinecraftServer server = player.level().getServer();
		int owed = Valley.of(server).count(OWED);
		int paid = Math.clamp(asked, 0, Math.min(owed, Valley.of(player).count(Valley.CHESTNUTS)));
		if (paid == 0) {
			return;
		}
		Valley.pay(player, -paid);
		Valley.change(server, l -> l.with(OWED, owed - paid));
		Errands.chink(player);
		if (paid == owed) {
			Errands.befriend(player, GuestKind.BURR, 2);
			say(player, burr, free(Valley.of(server)) ? "free" : "paid");
		}
	}

	private static void build(final ServerPlayer player, final GuestEntity burr) {
		MinecraftServer server = player.level().getServer();
		Ledger valley = Valley.of(server);
		int code = valley.count(House.SITE.wanted());
		int stage = House.stage(code);
		if (valley.count(OWED) > 0 || stage == House.MOST || code != valley.count(House.SITE.built())) {
			return;
		}
		if (!House.SITE.standing(server.overworld())) {
			say(player, burr, "yours");
			return;
		}
		Valley.change(server, l -> l.with(House.SITE.wanted(), code + 1).with(OWED, House.price(stage)));
		say(player, burr, "ordered", Component.translatable("house.woodland." + (stage + 1)));
	}

	private static void restyle(final ServerPlayer player, final GuestEntity burr, final int asked) {
		MinecraftServer server = player.level().getServer();
		Ledger valley = Valley.of(server);
		int code = valley.count(House.SITE.wanted());
		for (int part = 0; part < House.PARTS.size(); part++) {
			code = House.with(code, part, House.choice(asked, part));
		}
		int next = code;
		int price = restyling(valley, next);
		if (next == valley.count(House.SITE.wanted()) || Valley.of(player).count(Valley.CHESTNUTS) < price) {
			return;
		}
		if (!House.SITE.standing(server.overworld())) {
			say(player, burr, "yours");
			return;
		}
		Valley.pay(player, -price);
		Valley.change(server, l -> l.with(House.SITE.wanted(), next));
		Errands.chink(player);
		say(player, burr, "restyled");
	}
}
