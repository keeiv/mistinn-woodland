package life.shizune.woodland.client.notebook;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import life.shizune.woodland.guest.Post;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The letters somebody has had, newest first, and the one being read. */
final class LettersPage extends Page {
	private static final int ROW = 14;
	private static final int SHOWN = 11;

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

	private static List<Post.Letter> had() {
		Ledger person = Valley.of(Minecraft.getInstance().player);
		return Post.letters().stream().filter(l -> person.count("letter/" + l.id()) > 0)
			.sorted(Comparator.comparingInt((final Post.Letter l) -> -person.count("letter/" + l.id()))).toList();
	}

	@Override
	List<AbstractWidget> widgets(final int x, final int y) {
		List<AbstractWidget> rows = new ArrayList<>();
		List<Post.Letter> had = had();
		for (int i = this.first; i < Math.min(had.size(), this.first + SHOWN); i++) {
			Post.Letter letter = had.get(i);
			String start = I18n.get("letter.woodland." + letter.id()).replace("「", "");
			String words = I18n.get("guest.woodland." + letter.from()) + "  " + start;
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
		List<Post.Letter> had = had();
		Post.Letter own = had.stream().filter(l -> l.id().equals(reading)).findFirst().orElse(null);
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
}
