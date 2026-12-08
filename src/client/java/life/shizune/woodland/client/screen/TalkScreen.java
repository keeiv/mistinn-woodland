package life.shizune.woodland.client.screen;

import java.util.List;
import life.shizune.woodland.net.Ask;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Somebody speaks: their name, their words written out a letter at a time, and at the end what can be answered. */
public final class TalkScreen extends Screen {
	private static final int MOST_W = 360;
	private static final int H = 74;
	private static final int OPTION_W = 150;
	private static final float LETTERS_A_TICK = 1.6F;

	private final String guest;
	private final List<Component> lines;
	private final List<String> options;
	private int line;
	private float letters;

	public TalkScreen(final String guest, final List<Component> lines, final List<String> options) {
		super(Component.translatable("guest.woodland." + guest));
		this.guest = guest;
		this.lines = lines;
		this.options = options;
	}

	private int panelWidth() {
		return Math.min(MOST_W, this.width - 24);
	}

	private int left() {
		return (this.width - this.panelWidth()) / 2;
	}

	private int top() {
		return this.height - H - 30;
	}

	@Override
	protected void init() {
		if (this.line < this.lines.size() - 1 || !this.written()) {
			return;
		}
		int w = OPTION_W - 4;
		int x = this.left() + this.panelWidth() - w - 4;
		int y = this.top() - 19 * (this.options.size() + 1) - 9;
		for (String option : this.options) {
			this.addRenderableWidget(new Panel.Row(x, y, w, ItemStack.EMPTY, Component.translatable("option.woodland." + option), Component.empty(),
				() -> ClientPlayNetworking.send(new Ask(option, this.guest, 1))));
			y += 19;
		}
		this.addRenderableWidget(new Panel.Row(x, y, w, ItemStack.EMPTY, Component.translatable("option.woodland.bye"), Component.empty(), this::onClose));
	}

	private String words() {
		return this.lines.get(this.line).getString();
	}

	private boolean written() {
		return this.letters >= this.words().length();
	}

	@Override
	public void tick() {
		if (!this.written()) {
			this.letters += LETTERS_A_TICK;
			if (this.written()) {
				this.rebuildWidgets();
			}
		}
	}

	/** The rest of the line at once, or the next line. */
	public void onward() {
		if (!this.written()) {
			this.letters = this.words().length();
			this.rebuildWidgets();
		} else if (this.line < this.lines.size() - 1) {
			this.line++;
			this.letters = 0.0F;
			this.rebuildWidgets();
		}
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		this.onward();
		return true;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (event.isSelection() && this.getFocused() == null) {
			this.onward();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		int x = this.left();
		int y = this.top();
		int w = this.panelWidth();
		Panel.draw(g, x, y, w, H);
		int tag = this.font.width(this.title) + 16;
		g.fill(x + 10, y - 9, x + 10 + tag, y + 6, 0xFF1B3A35);
		g.outline(x + 10, y - 9, tag, 15, 0xFF7FBFA0);
		g.text(this.font, this.title, x + 18, y - 5, Panel.AMBER, false);
		// broken into lines whole, so that no word jumps down as it is written
		int left = (int) this.letters;
		int row = y + 15;
		for (String part : Lines.of(this.font, this.words(), w - 28)) {
			g.text(this.font, part.substring(0, Math.clamp(left, 0, part.length())), x + 14, row, Panel.TEXT, false);
			left -= part.length();
			row += 12;
		}
		if (!this.children().isEmpty()) {
			int tall = 19 * this.children().size();
			g.fill(x + w - OPTION_W - 4, y - tall - 12, x + w, y - 6, 0xD00B1817);
			g.outline(x + w - OPTION_W - 4, y - tall - 12, OPTION_W + 4, tall + 6, 0xFF3F6B5E);
		}
		if (this.written() && this.line < this.lines.size() - 1 && System.currentTimeMillis() / 400 % 2 == 0) {
			g.text(this.font, "▼", x + w - 16, y + H - 14, Panel.GREEN, false);
		}
	}
}
