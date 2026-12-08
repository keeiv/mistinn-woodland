package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.List;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * What two of them say to each other when one has dropped in on the other, for whoever happens to stand near. Each talk
 * is heard once, until all that those two have are used up; then they start again.
 */
final class Overheard {
	private static final int LINES = 3;
	private static final double APART = 5.0;
	private static final double NEAR = 7.0;
	/** Which two have something to say: the first speaks of it as its own. */
	private static final List<String> TALKS = List.of("burr_kettle", "burr_ringlet", "burr_longreed", "burr_frond", "ringlet_kettle", "ringlet_longreed", "ringlet_patter",
		"longreed_frond", "longreed_patter", "frond_kettle", "frond_patter", "kettle_patter", "whorl_burr", "whorl_ringlet", "whorl_frond", "whorl_kettle",
		"harmony_burr", "harmony_longreed", "harmony_patter");

	private Overheard() {
	}

	static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 60 == 10) {
				server.getPlayerList().getPlayers().forEach(Overheard::listen);
			}
		});
	}

	private static void listen(final ServerPlayer player) {
		int today = Almanac.day(player.level()) + 1;
		Ledger person = Valley.of(player);
		// one a day, and not while the fire has everybody together
		if (person.count("overheard") == today || player.isSpectator() || Rounds.teaHour(Almanac.hour(player.level()))) {
			return;
		}
		String best = null;
		for (String talk : TALKS) {
			String[] two = talk.split("_");
			GuestEntity one = Rounds.find(GuestKind.byId(two[0]));
			GuestEntity other = Rounds.find(GuestKind.byId(two[1]));
			if (one != null && other != null && one.distanceTo(player) < NEAR && other.distanceTo(player) < NEAR && one.distanceTo(other) < APART && !one.dozing() && !other.dozing()
				&& (best == null || person.count("chat/" + talk) < person.count("chat/" + best))) {
				best = talk;
			}
		}
		if (best != null) {
			String key = "chat/" + best;
			Valley.change(player, l -> l.with("overheard", today).with(key, l.count(key) + 1));
			List<Component> lines = new ArrayList<>();
			for (int i = 1; i <= LINES; i++) {
				lines.add(Component.translatable("chat.woodland." + best + "." + i));
			}
			Show.to(player, Show.TALE, "chat", lines);
		}
	}
}
