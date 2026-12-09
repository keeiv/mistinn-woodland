package life.shizune.woodland.time;

import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * What the sky has besides weather: a rainbow for a while after the rain, and curtains of light on clear winter nights,
 * every other night. Nobody has to be anywhere for them, and there is always another.
 */
public final class Sky {
	/** Seconds a rainbow stands, and how long it takes to come and go. */
	public static final int STANDS = 240;
	private static final float FADES = 12.0F;
	private static final String RAINED = "rained";
	private static boolean raining;

	private Sky() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> raining = server.overworld().isRaining());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			boolean now = server.overworld().isRaining();
			if (raining && !now && Almanac.season(server.overworld()) != Season.WINTER) {
				int second = (int) (server.overworld().getGameTime() / 20L);
				Valley.change(server, l -> l.with(RAINED, second));
			}
			raining = now;
		});
	}

	/** How plainly a rainbow stands in the sky, from 0 to 1. */
	public static float rainbow(final Level level) {
		int rained = Valley.of(level).count(RAINED);
		double hour = Almanac.hour(level);
		if (rained == 0 || level.isRaining() || hour < 6.0 || hour > 18.5) {
			return 0.0F;
		}
		float since = level.getGameTime() / 20.0F - rained;
		return since < 0.0F ? 0.0F : Mth.clamp(Math.min(since, STANDS - since) / FADES, 0.0F, 1.0F) * (float) Math.clamp(Math.min(hour - 6.0, 18.5 - hour) * 2.0, 0.0, 1.0);
	}

	/** How bright the curtains hang, from 0 to 1. */
	public static float curtains(final Level level) {
		double hour = Almanac.hour(level);
		double night = hour >= 12.0 ? hour - 19.5 : 5.0 - hour;
		if (night <= 0.0 || level.isRaining() || !Valley.of(level).has(Valley.RUNG) || Almanac.season(level) != Season.WINTER || (Almanac.dayOfSeason(level) + (hour < 12.0 ? 1 : 0)) % 2 != 0) {
			return 0.0F;
		}
		return (float) Math.min(night, 1.0);
	}
}
