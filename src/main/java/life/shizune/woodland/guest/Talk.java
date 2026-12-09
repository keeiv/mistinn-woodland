package life.shizune.woodland.guest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.time.Season;
import life.shizune.woodland.time.Sky;
import life.shizune.woodland.world.Hall;
import life.shizune.woodland.world.House;
import life.shizune.woodland.world.Isles;
import life.shizune.woodland.world.Store;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import org.jspecify.annotations.Nullable;

/**
 * What somebody says. Every line carries the conditions it is meant for ({@code data/woodland/talk.json}); of those
 * that fit the moment the one with the most conditions is said, and between equals the one heard longest ago. A line
 * does not come back within three days, so nobody says the same thing twice in a row.
 */
public final class Talk {
	/** How far ahead of everything else a word about what somebody holds comes. */
	private static final int HELD = 10;
	/** How many days without a word count as a good while. */
	public static final int AWAY = 7;
	/** What a line about the day itself is conditioned on. */
	private static final Set<String> TODAY = Set.of("hour", "season", "rain", "snow", "rainbow", "curtains", "tea", "happen", "contest");

	private static final int REST_DAYS = 3;

	/** One line: its place in the language files, and when it fits. */
	public record Line(String id, List<String> when) {
		/** How particular it is: the more it asks of the moment, the sooner it is said; what is in hand now, soonest. */
		public int weight() {
			return this.when.size() + (this.when.stream().anyMatch(c -> c.startsWith("hold:")) ? HELD : 0);
		}

		/** Everyday chat: said on any day, at most once somebody else it speaks of is about. */
		public boolean everyday() {
			return this.when.stream().allMatch(c -> c.startsWith("with:"));
		}

		/**
		 * Whether this is about the day itself (the hour, the weather, the season, the tea, what is on), which is said
		 * with the first word of the day and not again. Lines about how things stand (a debt, a thing not yet known, a
		 * bell not yet rung) carry news, and may come up whenever.
		 */
		public boolean aboutToday() {
			return this.when.stream().anyMatch(c -> TODAY.contains(c.contains(":") ? c.substring(0, c.indexOf(':')) : c));
		}
	}

	private static final Map<GuestKind, List<Line>> LINES = read();

	private Talk() {
	}

	private static Map<GuestKind, List<Line>> read() {
		Map<GuestKind, List<Line>> lines = new EnumMap<>(GuestKind.class);
		try (InputStream in = Objects.requireNonNull(Talk.class.getResourceAsStream("/data/woodland/talk.json"), "talk.json is missing")) {
			JsonObject all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (GuestKind kind : GuestKind.values()) {
				List<Line> own = new ArrayList<>();
				for (Map.Entry<String, JsonElement> line : all.getAsJsonObject(kind.id()).entrySet()) {
					String when = line.getValue().getAsString();
					own.add(new Line(line.getKey(), when.isBlank() ? List.of() : List.of(when.split(" "))));
				}
				lines.put(kind, List.copyOf(own));
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return lines;
	}

	public static List<Line> lines(final GuestKind kind) {
		return LINES.get(kind);
	}

	/** The line for this moment, remembered as heard; null when everything that fits was said in the last days. */
	public static @Nullable String pick(final ServerPlayer player, final GuestKind kind) {
		Ledger person = Valley.of(player);
		int today = Almanac.day(player.level());
		// the first word of the day is about the day: the hour, the weather, the season, what has happened; after that
		// it is everyday chat, or news of how things stand, but not the day again
		// its own mark, apart from the one counting talks for the day, which is kept another way
		int last = person.count("spoke/" + kind.id());
		boolean again = last == today + 1;
		// somebody who has not come round for a good while is told so first, in the guest's own way
		if (last > 0 && today + 1 - last >= AWAY) {
			Valley.change(player, l -> l.with("spoke/" + kind.id(), today + 1));
			return "talk.woodland." + kind.id() + ".away";
		}
		Line best = again ? best(player, kind, person, today, true) : null;
		if (best == null) {
			best = best(player, kind, person, today, false);
		}
		if (best == null) {
			return null;
		}
		String key = kind.id() + "." + best.id;
		Valley.change(player, l -> l.with("heard/" + key, Math.max(1, today + 1)).with("spoke/" + kind.id(), today + 1));
		return "talk.woodland." + key;
	}

	/** The line that fits best now among those rested: the most particular, and of those the longest unheard. */
	private static @Nullable Line best(final ServerPlayer player, final GuestKind kind, final Ledger person, final int today, final boolean everyday) {
		Line best = null;
		int bestHeard = 0;
		for (Line line : LINES.get(kind)) {
			if (everyday && line.aboutToday() && !line.when.contains("once")) {
				continue;
			}
			// stored a day late, so that zero means never
			int heard = person.count("heard/" + kind.id() + "." + line.id);
			boolean rested = heard == 0 || !line.when.contains("once") && today + 1 - heard >= REST_DAYS;
			if (rested && line.when.stream().allMatch(c -> fits(c, player, kind))
				&& (best == null || line.weight() > best.weight() || line.weight() == best.weight() && heard < bestHeard)) {
				best = line;
				bestHeard = heard;
			}
		}
		return best;
	}

	/** Whether one condition holds. */
	public static boolean fits(final String condition, final ServerPlayer player, final GuestKind kind) {
		int colon = condition.indexOf(':');
		String what = colon < 0 ? condition : condition.substring(0, colon);
		String value = colon < 0 ? "" : condition.substring(colon + 1);
		Ledger valley = Valley.of(player.level());
		double hour = Almanac.hour(player.level());
		return switch (what) {
			case "once" -> true;
			case "hour" -> Almanac.within(value, hour);
			case "season" -> Almanac.season(player.level()).name().equals(value.toUpperCase(Locale.ROOT));
			case "rain" -> player.level().isRaining() && Almanac.season(player.level()) != Season.WINTER;
			case "snow" -> player.level().isRaining() && Almanac.season(player.level()) == Season.WINTER;
			case "rainbow" -> Sky.rainbow(player.level()) > 0.0F;
			case "curtains" -> Sky.curtains(player.level()) > 0.0F;
			case "tea" -> Rounds.teaHour(hour);
			case "known" -> valley.has("name/" + value);
			case "unknown" -> !valley.has("name/" + value);
			case "with" -> GuestKind.byId(value).here(valley);
			case "names" -> valley.many("name/") >= Integer.parseInt(value);
			case "parts" -> Valley.parts(valley) >= Integer.parseInt(value);
			case "work" -> valley.has("work/" + value);
			case "friend" -> Valley.of(player).count("friend/" + kind.id()) >= Integer.parseInt(value);
			case "caller" -> Caller.here(valley) != null;
			case "cabin" -> Homes.has(kind, valley);
			case "cabins" -> Homes.many(valley) >= Integer.parseInt(value);
			case "settled" -> valley.many("settled/") >= Integer.parseInt(value);
			case "hat" -> WoodlandItems.HATS.containsValue(player.getItemBySlot(EquipmentSlot.HEAD).getItem());
			case "house" -> House.stage(valley.count(House.SITE.built())) >= Integer.parseInt(value);
			case "shop" -> Store.stage(valley) >= Integer.parseInt(value);
			case "hall" -> Hall.stage(valley) >= Integer.parseInt(value);
			case "isles" -> Valley.of(player.level()).count(Isles.FOUND) >= Integer.parseInt(value);
			case "mistling" -> Valley.of(player).has(Mistlings.OURS);
			case "mended" -> Valley.of(player).many("mended/") >= Integer.parseInt(value);
			case "shook" -> Valley.of(player).count("shook") > 0;
			case "lantern" -> Valley.of(player).count("lanterns") > 0;
			case "contest" -> Contest.running(player.level(), value);
			case "happen" -> Happenings.is(player.level(), value);
			case "cup" -> Valley.of(player).count("cups/" + value) > 0;
			case "journal" -> valley.count("journal/n") > 0;
			case "bells" -> valley.count("journal/bells") >= Integer.parseInt(value);
			case "painted" -> Valley.of(player).count("painted") > 0;
			case "drawn" -> Valley.of(player).count("drawn") > 0;
			case "dived" -> Valley.of(player).count("step/dived") > 0;
			case "belltune" -> !BellTune.of(valley).equals(BellTune.NONE);
			case "ownmail" -> Valley.of(player).count("posted") > 0;
			case "letter" -> Valley.of(player).count("letter/" + value) > 0;
			case "hold" -> BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).getPath().equals(value);
			case "owed" -> valley.count(Homestead.OWED) > 0;
			case "home" -> valley.has(Valley.HOME);
			case "before" -> !valley.has(Valley.HOME);
			case "silent" -> !valley.has(Valley.RUNG);
			default -> throw new IllegalArgumentException("talk.json: no such condition as " + condition);
		};
	}
}
