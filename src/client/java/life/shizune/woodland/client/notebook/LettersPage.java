package life.shizune.woodland.client.notebook;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import life.shizune.woodland.guest.OwnLetter;
import life.shizune.woodland.guest.Post;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Season;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The letters somebody has had, newest first, and the one being read. */
final class LettersPage extends Page {
	private static final int ROW = 14;
	private static final int SHOWN = 11;
	/** Before the number of a letter somebody wrote to themselves. */
	private static final String OWN = "own:";

	/** The letter being read: its id, who sent it and what was in it; kept while the book is shut. */
	private static String reading = "";
	private static String from = "";
	private static String gift = "";

	private int first;

	/** Opens the book at a letter that has just come out of the box. */
	static void read(final String id, final List<String> about) {
		reading = id;
		from = about.isEmpty() ? "" : about.getFirst();
		gift = about.isEmpty() ? "" : about.getLast();
	}

	/** A letter as the list shows it: its id, its place, who wrote it and how it starts. */
	private record Had(String id, int order, String from, String start) {
	}

	private static List<Had> had() {
		Player reader = Minecraft.getInstance().player;
		Ledger person = Valley.of(reader);
		List<Had> all = new ArrayList<>();
		for (Post.Letter letter : Post.letters()) {
			if (person.count("letter/" + letter.id()) > 0) {
				all.add(new Had(letter.id(), person.count("letter/" + letter.id()), I18n.get("guest.woodland." + letter.from()), I18n.get("letter.woodland." + letter.id()).replace("「", "")));
			}
		}
		List<OwnLetter> own = OwnLetter.of(reader);
		for (int i = 0; i < own.size(); i++) {
			if (own.get(i).order() > 0) {
				all.add(new Had(OWN + i, own.get(i).order(), I18n.get("screen.woodland.letters.own"), own.get(i).words().replace('\n', ' ')));
			}
		}
		all.sort(Comparator.comparingInt((final Had l) -> -l.order));
		return all;
	}

	@Override
	List<AbstractWidget> widgets(final int x, final int y) {
		List<AbstractWidget> rows = new ArrayList<>();
		List<Had> had = had();
		for (int i = this.first; i < Math.min(had.size(), this.first + SHOWN); i++) {
			Had letter = had.get(i);
			String words = letter.from + "  " + letter.start;
			rows.add(Written.row(x, y + 14 + (i - this.first) * ROW, WIDE, words, () -> read(letter.id(), List.of())));
		}
		return rows;
	}

	@Override
	boolean scroll(final int by) {
		int to = Math.clamp(this.first + by, 0, Math.max(0, had().size() - SHOWN));
		boolean moved = to != this.first;
		this.first = to;
		return moved;
	}

	@Override
	int state() {
		return had().size() * 100 + this.first;
	}

	@Override
	void draw(final GuiGraphicsExtractor g, final int x, final int y, final int mouseX, final int mouseY) {
		heading(g, Component.translatable("screen.woodland.letters"), x, y);
		List<Had> had = had();
		if (reading.startsWith(OWN)) {
			own(g, Integer.parseInt(reading.substring(OWN.length())), x + RIGHT, y);
			return;
		}
		Post.Letter own = Post.letters().stream().filter(l -> l.id().equals(reading) && had.stream().anyMatch(h -> h.id.equals(reading))).findFirst().orElse(null);
		if (own == null && from.isEmpty()) {
			if (had.isEmpty()) {
				write(g, Component.translatable("screen.woodland.letters.none"), x, y + 18, WIDE, SOFT);
			} else {
				read(had.getFirst().id(), List.of());
			}
			return;
		}
		int right = x + RIGHT;
		ItemStack enclosed = Post.gift(own == null ? gift : own.gift());
		int row = write(g, Component.translatable("letter.woodland." + reading), right, y + 4, WIDE, INK) + 4;
		Component name = Component.translatable("guest.woodland." + (own == null ? from : own.from()));
		g.text(font(), name, right + WIDE - font().width(name), row, RUST, false);
		g.item(enclosed, right, y + TALL - 26);
		write(g, Component.translatable("screen.woodland.letters.gift", enclosed.getCount() > 1
			? Component.translatable("screen.woodland.many", enclosed.getHoverName(), enclosed.getCount()) : enclosed.getHoverName()), right + 20, y + TALL - 22, WIDE - 20, SOFT);
	}

	/** One's own words, and the day they were posted. */
	private static void own(final GuiGraphicsExtractor g, final int which, final int x, final int y) {
		List<OwnLetter> all = OwnLetter.of(Minecraft.getInstance().player);
		if (which >= all.size()) {
			// another world's book was open last
			read("", List.of());
			return;
		}
		OwnLetter letter = all.get(which);
		int row = y + 4;
		for (String part : letter.words().split("\n")) {
			row = write(g, Component.literal(part), x, row, WIDE, INK);
		}
		Component day = Component.translatable("hud.woodland.day", Component.translatable("season.woodland." + Season.values()[letter.season() & 3].name().toLowerCase(Locale.ROOT)), letter.day());
		Component from = Component.translatable("screen.woodland.letters.from", day);
		g.text(font(), from, x + WIDE - font().width(from), Math.min(row + 4, y + TALL - 12), RUST, false);
	}
}
