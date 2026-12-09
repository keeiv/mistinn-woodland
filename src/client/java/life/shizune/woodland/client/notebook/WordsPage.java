package life.shizune.woodland.client.notebook;

import java.util.List;
import java.util.Locale;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Season;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The words on the left, a page each for fish, insects and finds; on the right what is written about the one pointed at, or pressed last. */
final class WordsPage extends Page {
	private static final int COLUMNS = 7;
	private static final int CELL = 19;
	/** Where the headings are left off from one opening of the book to the next. */
	private static Species.Kind shown = Species.Kind.FISH;

	private @Nullable Species kept;
	private @Nullable Species over;
	private Species.@Nullable Kind heading;

	@Override
	void draw(final GuiGraphicsExtractor g, final int x, final int y, final int mouseX, final int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		Ledger valley = Valley.of(mc.level);
		Ledger person = Valley.of(mc.player);
		this.over = null;
		this.heading = null;
		int third = WIDE / Species.Kind.values().length;
		for (Species.Kind kind : Species.Kind.values()) {
			int hx = x + kind.ordinal() * third;
			Component name = Component.translatable("screen.woodland.words." + kind.name().toLowerCase(Locale.ROOT));
			boolean over = mouseX >= hx && mouseX < hx + third && mouseY >= y - 2 && mouseY < y + 12;
			g.text(font(), name, hx + (third - font().width(name)) / 2, y, kind == shown ? RUST : over ? INK : SOFT, false);
			g.fill(hx + 2, y + 10, hx + third - 2, y + 11, kind == shown ? RUST : 0x506E4A30);
			this.heading = over ? kind : this.heading;
		}
		int i = 0;
		for (Species species : Species.all()) {
			if (species.kind() != shown) {
				continue;
			}
			int cx = x + i % COLUMNS * CELL;
			int cy = y + 18 + i / COLUMNS * CELL;
			boolean known = valley.has("name/" + species.id());
			g.fill(cx, cy, cx + CELL - 2, cy + CELL - 2, known ? 0x3047704A : 0x186E4A30);
			if (known) {
				g.item(new ItemStack(WoodlandItems.SPECIES.get(species.id())), cx + 1, cy + 1);
			} else {
				g.text(font(), "?", cx + 6, cy + 5, person.has("met/" + species.id()) ? SOFT : FAINT, false);
			}
			if (mouseX >= cx && mouseX < cx + CELL - 2 && mouseY >= cy && mouseY < cy + CELL - 2) {
				this.over = species;
			}
			if (species == this.over || this.over == null && species == this.kept) {
				g.outline(cx, cy, CELL - 2, CELL - 2, RUST);
			}
			i++;
		}
		Species one = this.over == null ? this.kept : this.over;
		int right = x + RIGHT;
		if (one == null) {
			int row = heading(g, Component.translatable("screen.woodland.words.count", valley.many("name/"), Species.all().size()), right, y);
			row = write(g, Component.translatable("screen.woodland.words.hint"), right, row + 2, WIDE, SOFT) + 12;
			Goals.write(g, right, heading(g, Component.translatable("screen.woodland.next"), right, row) + 1, 3);
		} else {
			about(g, right, y, one, valley.has("name/" + one.id()));
		}
	}

	/** What is written about one: everything once it has its word, and where and when to look until then. */
	private static void about(final GuiGraphicsExtractor g, final int x, final int y, final Species species, final boolean known) {
		ItemStack stack = new ItemStack(WoodlandItems.SPECIES.get(species.id()));
		int row = heading(g, stack.getHoverName(), x, y) + 2;
		if (known) {
			g.pose().pushMatrix();
			g.pose().translate(x + WIDE / 2 - 24, row);
			g.pose().scale(3.0F, 3.0F);
			g.item(stack, 0, 0);
			g.pose().popMatrix();
			row += 54;
		}
		MutableComponent seasons = Component.empty();
		for (Season season : Season.values()) {
			if (species.inSeason(season)) {
				seasons.append(Component.translatable("season.woodland." + season.name().toLowerCase(Locale.ROOT) + ".short")).append(" ");
			}
		}
		for (Component line : List.of(Component.translatable("place.woodland." + (species.zone() == null ? "adrift" : species.zone().getSerializedName())), seasons,
			Component.translatable(species.rain() ? "hours.woodland.rain" : "hours.woodland." + species.hours()))) {
			row = write(g, line, x, row, WIDE, SOFT) + 1;
		}
		if (known) {
			write(g, Component.translatable("page.woodland." + species.id()), x, row + 5, WIDE, INK);
		}
	}

	@Override
	boolean click() {
		if (this.heading != null) {
			shown = this.heading;
			this.kept = null;
			return true;
		}
		this.kept = this.over;
		return this.over != null;
	}
}
