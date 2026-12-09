package life.shizune.woodland.guest;

import java.util.List;
import java.util.regex.Pattern;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Now and then a neighbour who knows somebody a little asks them something small (mornings or evenings, roasted or
 * boiled) and remembers the answer. A few days later it comes up again, as something done because of it.
 */
public final class Questions {
	/** Each neighbour has this many, asked in turn. */
	public static final int EACH = 2;
	/** How good a friend one must be first; how many days apart questions come, from anybody; one first talk in how many. */
	private static final int FRIEND = 2;
	private static final int APART = 2;
	private static final int CHANCE = 3;
	/** How many days pass before the answer comes up again. */
	private static final int LATER = 2;

	private Questions() {
	}

	/** Asks the next question this neighbour has, if the time is right, instead of the day's first word. */
	static boolean ask(final ServerPlayer player, final GuestEntity guest, final boolean surely) {
		GuestKind kind = guest.kind();
		Ledger person = Valley.of(player);
		int today = Almanac.day(player.level()) + 1;
		int last = person.count("asked");
		int which = next(person, kind);
		if (which == 0 || person.count("friend/" + kind.id()) < FRIEND || last > 0 && today - last < APART
			|| !surely && guest.getRandom().nextInt(CHANCE) != 0) {
			return false;
		}
		Valley.change(player, l -> l.with("asked", today));
		String id = kind.id() + "." + which;
		Show.to(player, Show.TALK, kind.id(), List.of(Component.translatable("ask.woodland." + id, player.getDisplayName())), "q." + id + ".a", "q." + id + ".b");
		return true;
	}

	/** For the game test: asks now, if anything is left to ask and the last question was long enough ago. */
	public static boolean askNow(final ServerPlayer player, final GuestEntity guest) {
		return ask(player, guest, true);
	}

	/** The first of its questions not yet answered, counted from one; none left is zero. */
	public static int next(final Ledger person, final GuestKind kind) {
		for (int which = 1; which <= EACH; which++) {
			if (person.count("q/" + kind.id() + "." + which) == 0) {
				return which;
			}
		}
		return 0;
	}

	/** An answer, as q.guest.number.a or .b: kept, and thanked for in the neighbour's own way. */
	static void answer(final ServerPlayer player, final GuestEntity guest, final String what) {
		String[] parts = what.split(Pattern.quote("."));
		if (parts.length != 4 || !parts[1].equals(guest.kind().id()) || !parts[3].equals("a") && !parts[3].equals("b")) {
			return;
		}
		String id = parts[1] + "." + parts[2];
		int today = Almanac.day(player.level()) + 1;
		if (Valley.of(player).count("q/" + id) > 0) {
			return;
		}
		Valley.change(player, l -> l.with("q/" + id, parts[3].equals("a") ? 1 : 2).with("qday/" + id, today));
		Errands.befriend(player, guest.kind(), 1);
		Errands.say(player, guest, List.of(Component.translatable("answered.woodland." + id + "." + parts[3], player.getDisplayName())));
	}

	/** What a neighbour says, once, a few days after being answered: something it did because of it. */
	static @Nullable String recall(final ServerPlayer player, final GuestKind kind) {
		Ledger person = Valley.of(player);
		int today = Almanac.day(player.level()) + 1;
		for (int which = 1; which <= EACH; which++) {
			String id = kind.id() + "." + which;
			int answer = person.count("q/" + id);
			if (answer > 0 && !person.has("qsaid/" + id) && today - person.count("qday/" + id) >= LATER) {
				Valley.change(player, l -> l.with("qsaid/" + id));
				return "recall.woodland." + id + "." + (answer == 1 ? "a" : "b");
			}
		}
		return null;
	}
}
