package life.shizune.woodland.nature;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.time.Season;
import life.shizune.woodland.world.Zone;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * One of the eighty-four things whose words the forest lent away: what it is, where it lives, and when it shows itself.
 * The list is {@code data/woodland/species.json}, in the order the notebook shows it.
 */
public record Species(String id, Kind kind, @Nullable Zone zone, Set<String> isles, String seasons, String hours, boolean rain, Move move) {
	/** Fish, insects, and what the wind and the stream bring. */
	public enum Kind { FISH, INSECT, FIND }

	/** How it goes about in the world. */
	public enum Move { SWIM, FLUTTER, CRAWL, HOP, SKATE, LIE, SUNK }

	/** How far out the isles count when a price is made. */
	private static final int ISLES = 12;
	private static final String ADRIFT = "adrift:";
	private static final Map<String, Species> ALL = read();

	private static Map<String, Species> read() {
		Map<String, Species> all = new LinkedHashMap<>();
		try (InputStream in = Objects.requireNonNull(Species.class.getResourceAsStream("/data/woodland/species.json"), "species.json is missing")) {
			for (JsonElement row : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
				JsonArray r = row.getAsJsonArray();
				// "adrift:" and the kinds of isle it keeps to, for those that never come to the valley
				String place = r.get(2).getAsString();
				boolean adrift = place.startsWith(ADRIFT);
				Species species = new Species(r.get(0).getAsString(), Kind.valueOf(upper(r, 1)), adrift ? null : Zone.valueOf(upper(r, 2)),
					adrift ? Set.of(place.substring(ADRIFT.length()).split(",")) : Set.of(), r.get(3).getAsString(),
					r.get(4).getAsString(), r.get(5).getAsString().equals("rain"), Move.valueOf(upper(r, 6)));
				all.put(species.id, species);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return Collections.unmodifiableMap(all);
	}

	private static String upper(final JsonArray row, final int at) {
		return row.get(at).getAsString().toUpperCase(Locale.ROOT);
	}

	public static Collection<Species> all() {
		return ALL.values();
	}

	public static Species of(final String id) {
		return Objects.requireNonNull(ALL.get(id), id);
	}

	public static boolean exists(final String id) {
		return ALL.containsKey(id);
	}

	/** Whether it is about at this hour, in this season and weather. */
	public boolean about(final Level level) {
		return this.inSeason(Almanac.season(level)) && Almanac.within(this.hours, Almanac.hour(level)) && (!this.rain || level.isRaining());
	}

	public boolean inSeason(final Season season) {
		return this.seasons.indexOf(season.letter) >= 0;
	}

	/** What the shopkeeper gives for one: the pickier it is about its hours, the more. */
	public int price() {
		int price = this.kind == Kind.FIND ? 12 : 20;
		price += (4 - this.seasons.length()) * 6;
		price += switch (this.hours) {
			case "any" -> 0;
			case "dawn" -> 60;
			case "night" -> 12;
			default -> 5;
		};
		return price + (this.rain ? 25 : 0) + (this.zone == null ? ISLES : this.zone.ordinal()) * 3;
	}
}
