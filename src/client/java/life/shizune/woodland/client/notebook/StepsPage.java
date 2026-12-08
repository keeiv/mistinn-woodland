package life.shizune.woodland.client.notebook;

import java.util.List;
import java.util.Locale;
import life.shizune.woodland.client.screen.Lines;
import life.shizune.woodland.guest.Footprints;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Wishes;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Season;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** What has happened here, newest first, and what people have asked for. */
final class StepsPage extends Page {
	/** Where the notes begin, beside the names. */
	private static final int ASKED = 48;

	private int first;

	private static List<Footprints.Written> written() {
		return Footprints.written(Valley.of(Minecraft.getInstance().player));
	}

	@Override
	boolean scroll(final int by) {
		int to = Math.clamp(this.first + by, 0, Math.max(0, written().size() - 3));
		boolean moved = to != this.first;
		this.first = to;
		return moved;
	}

	@Override
	int state() {
		return this.first;
	}

	@Override
	void draw(final GuiGraphicsExtractor g, final int x, final int y, final int mouseX, final int mouseY) {
		List<Footprints.Written> written = written();
		int row = heading(g, Component.translatable("screen.woodland.steps"), x, y) + 1;
		if (written.isEmpty()) {
			write(g, Component.translatable("screen.woodland.steps.none"), x, row, WIDE, SOFT);
		}
		for (int i = this.first; i < written.size(); i++) {
			Footprints.Written step = written.get(i);
			if (row + 10 + Lines.of(font(), step.line(), WIDE).size() * 10 > y + TALL) {
				break;
			}
			String season = Season.values()[step.when() / 100].name().toLowerCase(Locale.ROOT);
			g.text(font(), Component.translatable("screen.woodland.steps.day", Component.translatable("season.woodland." + season), step.when() % 100), x, row, FAINT, false);
			row = write(g, step.line(), x, row + 10, WIDE, INK) + 4;
		}
		Ledger person = Valley.of(Minecraft.getInstance().player);
		int right = heading(g, Component.translatable("screen.woodland.asked"), x + RIGHT, y) + 1;
		boolean none = true;
		for (GuestKind kind : GuestKind.values()) {
			Component note = Wishes.note(person, kind);
			if (note != null) {
				none = false;
				Component name = Component.translatable("guest.woodland." + kind.id());
				g.text(font(), name, x + RIGHT, right, RUST, false);
				right = write(g, note, x + RIGHT + ASKED, right, WIDE - ASKED, INK) + 3;
			}
		}
		if (none) {
			write(g, Component.translatable("screen.woodland.asked.none"), x + RIGHT, right, WIDE, SOFT);
		}
	}
}
