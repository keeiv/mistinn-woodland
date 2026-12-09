package life.shizune.woodland.guest;

import java.util.List;
import java.util.Locale;
import java.util.Random;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Places;
import life.shizune.woodland.world.Renewal;
import life.shizune.woodland.world.Zone;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * 今天的小事. On about one day in two something small is different from the morning on, and everybody is told at six:
 * Burr has a corner of the stall cheaper, one part of the valley is busier with fish and small creatures, Kettle hands
 * round a taste of something at the fire (and how to make it, if it was one only a bottle tells of), or the wind has
 * blown in twice as many things to pick up. What falls on a day follows from the day alone, so the notebook knows it as
 * well as the valley does; the same thing never comes two days running, and a contest day is left to the contest.
 */
public final class Happenings {
	/** From when the day's happening is told. */
	public static final double FROM = 6.0;
	/** What Burr asks on a cheap day, out of a hundred. */
	private static final int SALE = 80;

	/** The small things that can happen. */
	public enum Kind {
		SALE, LIVELY, TASTING, WINDY;

		public String id() {
			return this.name().toLowerCase(Locale.ROOT);
		}
	}

	private Happenings() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 50 && Renewal.valley(server) && Valley.of(server).has(Valley.RUNG)) {
				server.getPlayerList().getPlayers().forEach(Happenings::look);
			}
		});
	}

	/** What is different today, if anything; null before six and on ordinary days. */
	public static @Nullable Kind today(final Level level) {
		return Almanac.hour(level) >= FROM ? on(level, Almanac.day(level)) : null;
	}

	/** What falls on a given day, from six in the morning. */
	public static @Nullable Kind on(final Level level, final int day) {
		Kind kind = drawn(level, day);
		return kind != null && kind == drawn(level, day - 1) ? null : kind;
	}

	/** The day's draw before it is compared with the day before. */
	private static @Nullable Kind drawn(final Level level, final int day) {
		Ledger valley = Valley.of(level);
		if (!valley.has(Valley.RUNG) || Math.floorMod(day, Almanac.DAYS_IN_SEASON) + 1 == Contest.DAY) {
			return null;
		}
		Random random = new Random(day * 6271L + 17L);
		if (random.nextInt(2) == 0) {
			return null;
		}
		// drawn from all of them, so that who has come back since does not change what was foretold
		Kind kind = Kind.values()[random.nextInt(Kind.values().length)];
		boolean can = switch (kind) {
			case SALE -> GuestKind.BURR.here(valley);
			case LIVELY -> Valley.parts(valley) > 1;
			case TASTING -> GuestKind.KETTLE.here(valley);
			case WINDY -> true;
		};
		return can ? kind : null;
	}

	/** Whether the given happening ("sale", "lively", "tasting") is today's. */
	public static boolean is(final Level level, final String id) {
		Kind kind = today(level);
		return kind != null && kind.id().equals(id);
	}

	/** Which part of the valley is busy today; null when none is. */
	public static @Nullable Zone lively(final Level level) {
		return today(level) == Kind.LIVELY ? busy(level, Almanac.day(level)) : null;
	}

	/** Which part of the valley would be busy on a given day, were it a busy day. */
	public static Zone busy(final Level level, final int day) {
		int open = Math.min(Valley.parts(Valley.of(level)), Zone.values().length);
		return Zone.values()[new Random(day * 3571L).nextInt(open)];
	}

	/** How many times the usual number of things lie about to be picked up today. */
	public static int blown(final Level level) {
		return today(level) == Kind.WINDY ? 2 : 1;
	}

	/** What a ware costs today. */
	public static int price(final Level level, final int price) {
		return today(level) == Kind.SALE ? Math.max(1, price * SALE / 100) : price;
	}

	/** In the morning, tells what is different; at tea on a tasting day, Kettle's dish for whoever sits by the fire. */
	private static void look(final ServerPlayer player) {
		Level level = player.level();
		Kind kind = today(level);
		if (kind == null) {
			return;
		}
		int today = Almanac.day(level) + 1;
		Ledger person = Valley.of(player);
		if (person.count("happen/told") != today) {
			Valley.change(player, l -> l.with("happen/told", today));
			Zone zone = lively(level);
			player.sendSystemMessage(Component.translatable("message.woodland.happen." + kind.id(),
				zone == null ? "" : Component.translatable("place.woodland." + zone.getSerializedName())), false);
		}
		if (kind == Kind.TASTING && Rounds.teaHour(Almanac.hour(level)) && person.count("happen/tasted") != today
			&& player.blockPosition().closerThan(Places.FIRE, 8.0)) {
			// a dish only found out from a bottle comes first, and once tasted its making is known
			List<Goods.Recipe> unknown = Kitchen.DISHES.stream().filter(r -> !r.known(person)).toList();
			List<Goods.Recipe> from = unknown.isEmpty() ? Kitchen.DISHES : unknown;
			Goods.Recipe recipe = from.get(new Random(today * 131L).nextInt(from.size()));
			Item dish = recipe.result();
			Valley.change(player, l -> {
				Ledger tasted = l.with("happen/tasted", today).with("tasted", l.count("tasted") + 1);
				return unknown.isEmpty() ? tasted : tasted.with("recipe/" + Goods.id(dish));
			});
			Story.give(player, new ItemStack(dish));
			player.sendSystemMessage(Component.translatable("message.woodland.happen.tasted", new ItemStack(dish).getHoverName()), false);
			if (!unknown.isEmpty()) {
				player.sendSystemMessage(Component.translatable("message.woodland.happen.learned", new ItemStack(dish).getHoverName()), false);
			}
		}
	}
}
