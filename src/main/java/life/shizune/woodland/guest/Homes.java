package life.shizune.woodland.guest;

import java.util.List;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.House;
import life.shizune.woodland.world.Nook;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

/**
 * Homes for the six who had none. Whenever another part of the player's cottage is finished, the carpenter has timber
 * over, and one more of them gets a house of its own, in the order they came to the valley.
 */
public final class Homes {
	private static final List<GuestKind> WITHOUT = List.of(GuestKind.BURR, GuestKind.LONGREED, GuestKind.KETTLE, GuestKind.FROND, GuestKind.PATTER, GuestKind.HARMONY);
	private static final int LOOK = 100;
	/** When whoever has a house leaves it in the morning. */
	private static final double UP = 7.0;

	private Homes() {
	}

	static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % LOOK == 0) {
				look(server);
			}
		});
	}

	private static void look(final MinecraftServer server) {
		Ledger valley = Valley.of(server);
		int timber = House.stage(valley.count(House.SITE.built()));
		for (GuestKind kind : WITHOUT) {
			if (timber > 0 && kind.here(valley)) {
				timber--;
				if (valley.count(nook(kind).site.wanted()) == 0) {
					nook(kind).settle(server.overworld());
				}
			}
		}
	}

	public static Nook nook(final GuestKind kind) {
		return Nook.valueOf(kind.name());
	}

	public static boolean has(final GuestKind kind, final Ledger valley) {
		return WITHOUT.contains(kind) && valley.count(nook(kind).site.built()) == 1;
	}

	static int many(final Ledger valley) {
		return (int) WITHOUT.stream().filter(kind -> has(kind, valley)).count();
	}

	/** Whether it is the hour to be indoors. */
	static boolean late(final double hour) {
		return hour >= Rounds.TEA_TO || hour < UP;
	}
}
