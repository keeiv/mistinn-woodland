package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import life.shizune.woodland.garden.FlowerBlock;
import life.shizune.woodland.garden.Hue;
import life.shizune.woodland.home.Paint;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.time.Season;
import life.shizune.woodland.time.Sky;
import life.shizune.woodland.world.Hall;
import life.shizune.woodland.world.House;
import life.shizune.woodland.world.IsleKind;
import life.shizune.woodland.world.Isles;
import life.shizune.woodland.world.Store;
import life.shizune.woodland.world.Zone;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import org.jspecify.annotations.Nullable;

/**
 * What has happened to somebody here, written down once it has. There is no list of what is still missing: a line that
 * has not come about yet is nowhere to be seen.
 */
public final class Footprints {
	private static final int STONES = 10;
	/** More than this at once is an older valley being caught up with, and goes unannounced. */
	private static final int NEWS = 2;

	/** One thing that may happen: its id, what its line names besides, and when it has come about. */
	private record Step(String id, @Nullable String names, BiPredicate<Ledger, ServerPlayer> happened) {
	}

	private static final List<Step> STEPS = steps();

	private Footprints() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 50) {
				server.getPlayerList().getPlayers().forEach(Footprints::look);
			}
		});
	}

	private static List<Step> steps() {
		List<Step> all = new ArrayList<>();
		valley(all, "rung", l -> l.has(Valley.RUNG));
		for (int many : new int[] {1, 10, 25, 50}) {
			valley(all, "word" + many, l -> l.many("name/") >= many);
		}
		counted(all, "shard", "shards", 1, 30);
		person(all, "mended1", p -> Valley.of(p).many("mended/") > 0);
		person(all, "mended12", p -> Valley.of(p).many("mended/") >= Mending.THINGS.size());
		person(all, "belltune", p -> Valley.of(p).count("belltune") > 0);
		person(all, "dived", p -> Species.all().stream().anyMatch(s -> s.move() == Species.Move.SUNK && Valley.of(p).has("met/" + s.id())));
		person(all, "ownread1", p -> Valley.of(p).count("ownread") > 0);
		valley(all, "word84", l -> l.many("name/") >= Species.all().size());
		for (int i = 1; i < Zone.values().length; i++) {
			int parts = i + 1;
			String place = Zone.values()[i].getSerializedName();
			all.add(new Step("place/" + place, "place.woodland." + place, (l, p) -> !l.has(Valley.FREE) && Valley.parts(l) >= parts));
		}
		valley(all, "home", l -> l.has(Valley.HOME));
		for (Work work : Work.values()) {
			all.add(new Step("work/" + work.id(), "work.woodland." + work.id(), (l, p) -> l.has("work/" + work.id())));
		}
		for (int stage : new int[] {1, 3, 6}) {
			valley(all, "house" + stage, l -> House.stage(l.count(House.SITE.built())) >= stage);
		}
		valley(all, "free", Homestead::free);
		valley(all, "shop1", l -> Store.stage(l) >= 1);
		valley(all, "shop3", l -> Store.stage(l) >= 3);
		valley(all, "hall1", l -> Hall.stage(l) >= 1);
		valley(all, "hall3", l -> Hall.stage(l) >= 3);
		counted(all, "letter", "letters", 1, 10);
		person(all, "letters", p -> Valley.of(p).many("letter/") >= Post.letters().size());
		counted(all, "bottle", "bottles", 1, 10);
		counted(all, "contest", "contests", 1, 10);
		counted(all, "tasted", "tasted", 1);
		counted(all, "bargain", "bargains", 1, 10);
		counted(all, "blown", "blown", 1, 20);
		person(all, "contestwon", p -> Valley.of(p).count("contestwins") > 0);
		counted(all, "journal", "journals", 1);
		person(all, "journal5", p -> Valley.of(p).count("journal/best") >= 5);
		counted(all, "planted", "planted", 1, 10);
		counted(all, "errand", "errands", 1, 10, 50);
		valley(all, "tale1", l -> l.count("tales") >= 1);
		valley(all, "tale12", l -> l.count("tales") >= NightTea.TALES);
		for (Evening evening : Evening.values()) {
			all.add(new Step("evening/" + evening.id(), "evening.woodland." + evening.id(), (l, p) -> Valley.of(p).has("evening/" + evening.id())));
		}
		person(all, "visit", p -> Valley.of(p).count("visits") >= 1);
		person(all, "stones", p -> Valley.of(p).many("stone/") >= STONES);
		person(all, "caller1", p -> Valley.of(p).many("caller/") >= 1);
		valley(all, "cabin1", l -> Homes.many(l) >= 1);
		valley(all, "cabin6", l -> Homes.many(l) >= 6);
		valley(all, "settled1", l -> l.many("settled/") >= 1);
		valley(all, "settled4", l -> l.many("settled/") >= Caller.values().length);
		person(all, "caller4", p -> Valley.of(p).many("caller/") >= Caller.values().length);
		for (GuestKind kind : GuestKind.values()) {
			if (kind != GuestKind.HARMONY) {
				all.add(new Step("friend/" + kind.id(), "guest.woodland." + kind.id(), (l, p) -> l.has("note/" + kind.id())));
			}
		}
		for (Season season : Season.values()) {
			String name = season.name().toLowerCase(Locale.ROOT);
			all.add(new Step("season/" + name, "season.woodland." + name, (l, p) -> Almanac.season(p.level()) == season));
		}
		person(all, "rainbow", p -> Sky.rainbow(p.level()) > 0.5F && p.level().canSeeSky(p.blockPosition()));
		person(all, "curtains", p -> Sky.curtains(p.level()) > 0.5F && p.level().canSeeSky(p.blockPosition()));
		counted(all, "songs", "songs", 1);
		person(all, "piece9", p -> Piece.next(Valley.of(p)) == null);
		person(all, "song6", p -> Song.next(Valley.of(p)) == null);
		person(all, "cup1", p -> Valley.of(p).many("cup/") >= 1);
		person(all, "cup9", p -> Valley.of(p).many("cup/") >= GuestKind.values().length);
		person(all, "mistling", p -> Valley.of(p).has(Mistlings.OURS));
		valley(all, "isle1", l -> l.count(Isles.FOUND) >= 1);
		person(all, "islename", p -> Valley.of(p).has("namedisle"));
		person(all, "isle12", p -> Valley.of(p).many("islekind/") >= IsleKind.values().length);
		counted(all, "drawn", "drawn", 1, 30);
		person(all, "gesture10", p -> Valley.of(p).many("gesture/") >= Gesture.values().length);
		counted(all, "shook", "shook", 1);
		counted(all, "lantern", "lanterns", 1, 5);
		person(all, "painted", p -> Valley.of(p).count("painted") > 0);
		person(all, "paints", p -> Valley.of(p).many(Paint.KNOWN) >= Paint.values().length - 1);
		counted(all, "cake", "cakes", 1, 9);
		person(all, "year", p -> Valley.of(p).count("years") >= 1);
		counted(all, "snowball", "snowballs", 1);
		person(all, "snowman", p -> p.getInventory().contains(s -> s.is(Furniture.of("snowman").asItem())));
		person(all, "star", p -> p.getInventory().countItem(WoodlandItems.STAR_SHARD) > 0);
		person(all, "night", p -> p.getInventory().contains(s -> s.getItem() instanceof BlockItem block && block.getBlock() instanceof FlowerBlock flower && flower.hue() == Hue.NIGHT));
		person(all, "hat", p -> WoodlandItems.HATS.containsValue(p.getItemBySlot(EquipmentSlot.HEAD).getItem()));
		person(all, "dish", p -> p.getInventory().contains(s -> WoodlandItems.DISHES.containsValue(s.getItem())));
		return List.copyOf(all);
	}

	private static void valley(final List<Step> all, final String id, final Predicate<Ledger> happened) {
		all.add(new Step(id, null, (l, p) -> happened.test(l)));
	}

	private static void person(final List<Step> all, final String id, final Predicate<ServerPlayer> happened) {
		all.add(new Step(id, null, (l, p) -> happened.test(p)));
	}

	private static void counted(final List<Step> all, final String id, final String key, final int... marks) {
		for (int many : marks) {
			person(all, id + many, p -> Valley.of(p).count(key) >= many);
		}
	}

	/** Writes down whatever has come about since the last look, with the day. */
	private static void look(final ServerPlayer player) {
		Ledger valley = Valley.of(player.level());
		if (!valley.has(Valley.RUNG) || player.isSpectator()) {
			return;
		}
		List<Step> fresh = STEPS.stream().filter(s -> Valley.of(player).count("step/" + s.id) == 0 && s.happened.test(valley, player)).toList();
		if (fresh.isEmpty()) {
			return;
		}
		int when = Almanac.season(player.level()).ordinal() * 100 + Almanac.dayOfSeason(player.level());
		Valley.change(player, l -> {
			Ledger next = l;
			for (Step step : fresh) {
				int order = next.count("steps") + 1;
				next = next.with("steps", order).with("step/" + step.id, order * 1000 + when);
			}
			return next;
		});
		if (fresh.size() <= NEWS) {
			player.sendSystemMessage(Component.translatable("message.woodland.step", line(fresh.getLast())), true);
		}
	}

	private static Component line(final Step step) {
		int slash = step.id.indexOf('/');
		return step.names == null ? Component.translatable("step.woodland." + step.id)
			: Component.translatable("step.woodland." + step.id.substring(0, slash), Component.translatable(step.names));
	}

	/** One line as it stands in the book: what happened, and its day as the hundreds of the season and the day in it. */
	public record Written(Component line, int when) {
	}

	/** Everything written down for somebody, newest first. */
	public static List<Written> written(final Ledger person) {
		return STEPS.stream().filter(s -> person.count("step/" + s.id) > 0).sorted(Comparator.comparingInt((final Step s) -> -person.count("step/" + s.id)))
			.map(s -> new Written(line(s), person.count("step/" + s.id) % 1000)).toList();
	}
}
