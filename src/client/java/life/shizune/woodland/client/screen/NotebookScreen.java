package life.shizune.woodland.client.screen;

import java.util.List;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Story;
import life.shizune.woodland.guest.Work;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Season;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The notebook: the fifty-six words on one page, and on the other everybody who lives here and what to do next. */
public final class NotebookScreen extends Screen {
	private static final int W = 384;
	private static final int H = 220;
	private static final int COLUMNS = 14;
	private static final int CELL = 25;

	private boolean people;

	public NotebookScreen(final boolean people) {
		super(Component.translatable("screen.woodland.notebook"));
		this.people = people;
	}

	private int left() {
		return (this.width - W) / 2;
	}

	private int top() {
		return Math.max(4, (this.height - H) / 2);
	}

	@Override
	protected void init() {
		int x = this.left() + W - 12;
		x = this.tab(x, "screen.woodland.people", () -> this.turn(true));
		x = this.tab(x, "screen.woodland.words", () -> this.turn(false));
		boolean trusted = this.minecraft.hasSingleplayerServer() || this.minecraft.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
		if (trusted && Valley.of(this.minecraft.level).has(Valley.FREE)) {
			this.tab(x, this.minecraft.player.isCreative() ? "screen.woodland.creative.off" : "screen.woodland.creative.on", () -> {
				ClientPlayNetworking.send(new Ask("creative", "", 1));
				this.onClose();
			});
		}
	}

	private int tab(final int right, final String key, final Runnable press) {
		Component words = Component.translatable(key);
		int w = this.font.width(words) + 14;
		this.addRenderableWidget(new Panel.Row(right - w, this.top() + 7, w, ItemStack.EMPTY, words, Component.empty(), press));
		return right - w - 4;
	}

	private void turn(final boolean toPeople) {
		this.people = toPeople;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (life.shizune.woodland.client.WoodlandClient.NOTEBOOK.matches(event)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		int x = this.left();
		int y = this.top();
		Ledger valley = Valley.of(this.minecraft.level);
		Panel.draw(g, x, y, W, H);
		g.text(this.font, this.title, x + 12, y + 12, Panel.AMBER, false);
		g.text(this.font, Component.literal(valley.many("name/") + " / " + Species.all().size()), x + 18 + this.font.width(this.title), y + 12, Panel.SOFT, false);
		if (this.people) {
			this.everybody(g, x + 12, y + 32, valley);
		} else {
			this.words(g, x + 17, y + 32, valley, mouseX, mouseY);
		}
	}

	private void words(final GuiGraphicsExtractor g, final int x, final int y, final Ledger valley, final int mouseX, final int mouseY) {
		Species over = null;
		int i = 0;
		for (Species species : Species.all()) {
			int cx = x + i % COLUMNS * CELL;
			int cy = y + i / COLUMNS * CELL;
			boolean known = valley.has("name/" + species.id());
			g.fill(cx, cy, cx + CELL - 2, cy + CELL - 2, known ? 0x503F6B5E : 0x30000000);
			if (known) {
				g.item(new ItemStack(WoodlandItems.SPECIES.get(species.id())), cx + 3, cy + 3);
			} else {
				g.text(this.font, "?", cx + 9, cy + 8, Valley.of(this.minecraft.player).has("met/" + species.id()) ? Panel.SOFT : 0xFF2E4A44, false);
			}
			if (mouseX >= cx && mouseX < cx + CELL - 2 && mouseY >= cy && mouseY < cy + CELL - 2) {
				g.outline(cx, cy, CELL - 2, CELL - 2, Panel.AMBER);
				over = species;
			}
			i++;
		}
		this.page(g, x, y + 4 * CELL + 8, over, over != null && valley.has("name/" + over.id()));
	}

	/** What is written about one: everything once it has its word, and where and when to look until then. */
	private void page(final GuiGraphicsExtractor g, final int x, final int y, final @Nullable Species species, final boolean known) {
		if (species == null) {
			g.text(this.font, Component.translatable("screen.woodland.words.hint"), x, y, Panel.DIM, false);
			return;
		}
		g.text(this.font, new ItemStack(WoodlandItems.SPECIES.get(species.id())).getHoverName(), x, y, Panel.AMBER, false);
		MutableComponent where = Component.translatable("place.woodland." + species.zone().getSerializedName()).append(" · ");
		for (Season season : Season.values()) {
			if (species.inSeason(season)) {
				where.append(Component.translatable("season.woodland." + season.name().toLowerCase(java.util.Locale.ROOT) + ".short")).append(" ");
			}
		}
		where.append("· ").append(Component.translatable(species.rain() ? "hours.woodland.rain" : "hours.woodland." + species.hours()));
		g.text(this.font, where, x, y + 13, Panel.SOFT, false);
		if (known) {
			int line = y + 29;
			for (String part : Lines.of(this.font, Component.translatable("page.woodland." + species.id()), W - 40)) {
				g.text(this.font, part, x, line, Panel.TEXT, false);
				line += 11;
			}
		}
	}

	private void everybody(final GuiGraphicsExtractor g, final int x, final int y, final Ledger valley) {
		Ledger person = Valley.of(this.minecraft.player);
		int line = y;
		for (GuestKind kind : GuestKind.values()) {
			boolean here = kind.here(valley);
			g.text(this.font, here ? Component.translatable("guest.woodland." + kind.id()) : Component.literal("……"), x, line, here ? Panel.TEXT : Panel.DIM, false);
			if (here) {
				int leaves = Math.min(6, person.count("friend/" + kind.id()) / 3);
				g.text(this.font, "♣".repeat(leaves), x + 72, line, Panel.GREEN, false);
				if (valley.has("note/" + kind.id())) {
					g.text(this.font, "♪", x + 116, line, Panel.AMBER, false);
				}
			}
			line += 14;
		}
		int right = x + 144;
		int row = y;
		g.text(this.font, Component.translatable("screen.woodland.next"), right, row, Panel.AMBER, false);
		row += 14;
		for (Component goal : goals(valley)) {
			for (String part : Lines.of(this.font, goal, W - 172)) {
				g.text(this.font, part, right, row, Panel.TEXT, false);
				row += 11;
			}
			row += 4;
		}
	}

	/** What there is to do now, nearest first. */
	static List<Component> goals(final Ledger valley) {
		if (!valley.has(Valley.RUNG)) {
			return List.of(Component.translatable(valley.has(Valley.HUNG) ? "goal.woodland.ring" : "goal.woodland.hang"));
		}
		List<Component> goals = new java.util.ArrayList<>();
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
		for (Work work : Work.values()) {
			if (!work.built(valley) && GuestKind.RINGLET.here(valley)) {
				goals.add(Component.translatable("goal.woodland.work", Component.translatable("work.woodland." + work.id())));
				break;
			}
		}
		goals.add(Component.translatable("goal.woodland.tea"));
		return goals;
	}
}
