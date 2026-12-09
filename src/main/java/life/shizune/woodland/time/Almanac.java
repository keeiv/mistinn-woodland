package life.shizune.woodland.time;

import java.time.ZonedDateTime;
import java.util.Locale;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.Level;

/**
 * The valley's days. By the forest's own time a day lasts forty-eight minutes and a season seven days; by the clock on
 * the wall the valley keeps the hour and month of the computer its world runs on. Until the bell first rings no time
 * passes at all.
 */
public final class Almanac {
	public static final int DAY = 24000;
	public static final int DAYS_IN_SEASON = 7;
	/** Forty-eight minutes to a day. */
	private static final float FOREST_RATE = 24000.0F / (48 * 60 * 20);
	/** Three in the afternoon: the light the story opens in. */
	private static final int FIRST_HOUR = 9000;

	private Almanac() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 0) {
				keep(server);
			}
		});
	}

	private static Holder<WorldClock> clock(final MinecraftServer server) {
		return server.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(WorldClocks.OVERWORLD);
	}

	/** Puts the clock where it belongs: stopped before the bell, then at the forest's pace or with the wall clock. */
	public static void keep(final MinecraftServer server) {
		Ledger valley = Valley.of(server);
		Holder<WorldClock> clock = clock(server);
		boolean running = valley.has(Valley.RUNG);
		boolean own = valley.has(Valley.OWN_CLOCK);
		if (server.clockManager().getInstance(clock).isPaused() == (running && !own)) {
			server.clockManager().setPaused(clock, !running || own);
		}
		if (!running) {
			if (time(server.overworld()) != FIRST_HOUR) {
				server.clockManager().setTotalTicks(clock, FIRST_HOUR);
			}
		} else if (own) {
			ZonedDateTime now = ZonedDateTime.now();
			// a Minecraft day starts at six in the morning
			long total = (now.toLocalDate().toEpochDay() - 20000L) * DAY + (now.toLocalTime().toSecondOfDay() - 6 * 3600L) * 1000L / 3600L;
			if (Math.abs(total - time(server.overworld())) > 4) {
				server.clockManager().setTotalTicks(clock, total);
			}
			Season season = Season.values()[Math.floorMod(now.getMonthValue() - 3, 12) / 3];
			Valley.change(server, l -> l.with("season", season.ordinal()));
		} else if (server.clockManager().getInstance(clock).rate() != FOREST_RATE) {
			server.clockManager().setRate(clock, FOREST_RATE);
		}
	}

	private static long time(final Level level) {
		return level.getOverworldClockTime();
	}

	/** The hour, 0 to 24, with its minutes as a fraction. */
	public static double hour(final Level level) {
		return Math.floorMod(time(level) + 6000L, (long) DAY) / 1000.0;
	}

	/** The day, counted from morning to morning at six; it only ever grows. */
	public static int day(final Level level) {
		return (int) Math.floorDiv(time(level), (long) DAY);
	}

	public static Season season(final Level level) {
		Ledger valley = Valley.of(level);
		return valley.has(Valley.OWN_CLOCK) ? Season.values()[valley.count("season") & 3] : Season.values()[Math.floorMod(Math.floorDiv(day(level), DAYS_IN_SEASON), 4)];
	}

	/** The day of the season, from one; with the wall clock too a season keeps its round of seven days, and only its name follows the month. */
	public static int dayOfSeason(final Level level) {
		return Math.floorMod(day(level), DAYS_IN_SEASON) + 1;
	}

	public static boolean night(final double hour) {
		return hour >= 19.0 || hour < 5.0;
	}

	/** Whether an hour belongs to a stretch of the day: any, day, night or dawn. */
	public static boolean within(final String stretch, final double hour) {
		return switch (stretch) {
			case "day" -> !night(hour);
			case "night" -> night(hour);
			case "dawn" -> hour >= 4.0 && hour < 8.0;
			case "evening" -> hour >= 17.0 && hour < 21.0;
			default -> true;
		};
	}

	/** The hour as it is written on the screen, to ten minutes. */
	public static String written(final Level level) {
		double hour = hour(level);
		return String.format(Locale.ROOT, "%02d:%d0", (int) hour, (int) ((hour - (int) hour) * 6.0));
	}
}
