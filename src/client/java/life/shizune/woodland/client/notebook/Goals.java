package life.shizune.woodland.client.notebook;

import java.util.ArrayList;
import java.util.List;
import life.shizune.woodland.guest.Caller;
import life.shizune.woodland.guest.Contest;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Happenings;
import life.shizune.woodland.guest.Journal;
import life.shizune.woodland.guest.NameDays;
import life.shizune.woodland.guest.Story;
import life.shizune.woodland.guest.Work;
import life.shizune.woodland.nature.Lanterns;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.time.Sky;
import life.shizune.woodland.world.Isles;
import life.shizune.woodland.world.Zone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/** What there is to do now, nearest first: the story, then whatever the day has brought. */
public final class Goals {
	private Goals() {
	}

	/** Writes the first few of them down; returns the next free row. */
	static int write(final GuiGraphicsExtractor g, final int x, final int y, final int most) {
		Minecraft mc = Minecraft.getInstance();
		List<Component> goals = now(mc.level, Valley.of(mc.level), Valley.of(mc.player));
		int row = y;
		for (Component goal : goals.subList(0, Math.min(most, goals.size()))) {
			row = Page.write(g, goal, x, row, Page.WIDE, Page.INK) + 5;
		}
		return row;
	}

	/** What there is to do now, nearest first, for screens other than the notebook; nothing outside a world. */
	public static List<Component> now() {
		Minecraft mc = Minecraft.getInstance();
		return mc.level == null || mc.player == null ? List.of() : now(mc.level, Valley.of(mc.level), Valley.of(mc.player));
	}

	private static List<Component> now(final Level level, final Ledger valley, final Ledger person) {
		if (!valley.has(Valley.RUNG)) {
			// the very first things, with the key that does them, for somebody who has never played
			Component use = Component.keybind("key.use");
			return List.of(valley.has(Valley.HUNG) ? Component.translatable("goal.woodland.ring", use)
				: Component.translatable("goal.woodland.hang", Component.translatable(WoodlandItems.BELL_HEART.getDescriptionId()), use));
		}
		List<Component> goals = new ArrayList<>();
		int gate = Valley.nextGate(valley);
		if (gate > 0) {
			goals.add(Component.translatable("goal.woodland.words", valley.many("name/"), gate));
		} else if (valley.has(Valley.HOME) || valley.has(Valley.FREE)) {
			goals.add(Component.translatable("goal.woodland.live"));
		} else if (Story.readyForChord(valley)) {
			goals.add(Component.translatable("goal.woodland.chord"));
		} else {
			goals.add(Component.translatable("goal.woodland.notes", valley.many("note/"), GuestKind.notes()));
		}
		today(goals, level, valley, person);
		Work work = Work.next(valley);
		if (work != null && GuestKind.RINGLET.here(valley)) {
			goals.add(Component.translatable("goal.woodland.work", Component.translatable("work.woodland." + work.id())));
		}
		// the raft is only said to be there; without this nobody learns that its bell takes them anywhere
		if (valley.count(Isles.SITE.built()) > 0 && valley.count(Isles.FOUND) == 0) {
			goals.add(Component.translatable("goal.woodland.raft", Isles.REEDS, Component.keybind("key.use")));
		}
		int bells = valley.count("journal/bells");
		if (valley.count("journal/n") > 0 && bells < 5) {
			String tip = Journal.TIPS[Math.clamp(valley.count("journal/tip") - 1, 0, Journal.TIPS.length - 1)];
			goals.add(Component.translatable("goal.woodland.journal", bells, Component.translatable("goal.woodland.journal." + tip)));
		}
		goals.add(Component.translatable("goal.woodland.tea"));
		return goals;
	}

	/** What will not look the same tomorrow. */
	private static void today(final List<Component> goals, final Level level, final Ledger valley, final Ledger person) {
		if (Sky.rainbow(level) > 0.0F || Sky.curtains(level) > 0.0F) {
			goals.add(Component.translatable("goal.woodland.sky"));
		}
		for (GuestKind kind : GuestKind.values()) {
			if (kind.here(valley) && NameDays.open(level, person, kind)) {
				goals.add(Component.translatable("goal.woodland.cake", Component.translatable("guest.woodland." + kind.id())));
				break;
			}
		}
		if (valley.count("lantern") == Lanterns.CAUGHT) {
			goals.add(Component.translatable("goal.woodland.lantern", Component.translatable("place.woodland." + Zone.at(valley.count(Lanterns.X), valley.count(Lanterns.Z)).getSerializedName())));
		}
		Happenings.Kind happening = Happenings.today(level);
		if (happening != null && !(happening == Happenings.Kind.TASTING && person.count("happen/tasted") == Almanac.day(level) + 1)) {
			Zone busy = Happenings.lively(level);
			goals.add(Component.translatable("goal.woodland.happen." + happening.id(), busy == null ? "" : Component.translatable("place.woodland." + busy.getSerializedName())));
		}
		Contest.Kind contest = Contest.open(level);
		if (contest != null) {
			goals.add(Component.translatable("goal.woodland.contest." + contest.id(), Contest.score(level, person)));
		}
		Caller caller = Caller.here(valley);
		if (caller != null) {
			goals.add(Component.translatable("goal.woodland.caller", Component.translatable("guest.woodland." + caller.id())));
		}
		// Whorl can tell what tomorrow brings, as it can tell the weather; last, being only a thing to look forward to
		int day = Almanac.day(level);
		Happenings.Kind tomorrow = valley.has(Valley.RUNG) && GuestKind.WHORL.here(valley) ? Happenings.on(level, day + 1) : null;
		if (tomorrow != null) {
			goals.add(Component.translatable("goal.woodland.happen.tomorrow." + tomorrow.id(),
				Component.translatable("place.woodland." + Happenings.busy(day + 1).getSerializedName())));
		}
	}
}
