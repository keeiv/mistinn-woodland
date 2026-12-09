package life.shizune.woodland.client.screen;

import java.util.List;
import life.shizune.woodland.net.Ask;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Somebody speaks: their name, their words written out a letter at a time, and at the end what can be answered. */
public final class TalkScreen extends Screen {
	private static final int MOST_W = 360;
	private static final int H = 74;
	private static final int OPTION_W = 150;
	private static final float LETTERS_A_TICK = 1.6F;
	private static final int ART_W = 200;
	private static final int ART_H = 215;
	private static final int PICTURE_W = 70;
	private static final int PICTURE_H = 75;

	private final String guest;
	private final List<Component> lines;
	private final List<String> options;
	private final Voices.Voice voice;
	private final @Nullable Identifier picture;
	private int line;
	private float letters;
	/** Ticks the writing waits, after a full stop or a comma. */
	private int resting;
	/** Letters said since the voice last sounded. */
	private int since;
	/** Ticks the guest has been speaking, for their picture to bob; and when its voice last sounded. */
	private int speaking;
	private int lastNote = -Voices.GAP;

	public TalkScreen(final String guest, final List<Component> lines, final List<String> options) {
		super(Component.translatable("guest.woodland." + guest));
		this.guest = guest;
		this.lines = lines;
		this.options = options;
		this.voice = Voices.of(guest);
		this.picture = Voices.picture(guest);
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

	/** Whether the line is all written out. */
	public boolean written() {
		return this.letters >= this.words().length();
	}

	@Override
	public void tick() {
		if (this.written()) {
			return;
		}
		if (this.resting > 0) {
			this.resting--;
			return;
		}
		this.speaking++;
		String words = this.words();
		int from = (int) this.letters;
		this.letters = Math.min(this.letters + LETTERS_A_TICK, words.length());
		// each letter passed is said, now and then aloud; a mark ends the step there, and the writing waits a beat
		for (int i = from; i < (int) this.letters; i++) {
			char c = words.charAt(i);
			if (Voices.said(c) && ++this.since >= this.voice.every() && this.speaking - this.lastNote >= Voices.GAP) {
				this.since = 0;
				this.lastNote = this.speaking;
				Voices.say(this.voice, c);
			}
			int rest = Voices.rest(c);
			if (rest > 0 && i + 1 < words.length() && Voices.rest(words.charAt(i + 1)) == 0) {
				this.letters = i + 1;
				this.resting = rest;
				break;
			}
		}
		if (this.written()) {
			this.rebuildWidgets();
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
			this.resting = 0;
			this.since = this.voice.every() - 1;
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
		int tagX = x + 10;
		if (this.picture != null) {
			// the guest stands on the box's edge while it speaks, and hops a little with its words
			float hop = !this.written() && this.resting == 0 ? Math.abs(Mth.sin((this.speaking + a) * 0.9F)) * 2.0F : 0.0F;
			int top = y - PICTURE_H + 6 - Math.round(hop);
			g.blit(RenderPipelines.GUI_TEXTURED, this.picture, x + 4, top, 0.0F, 0.0F, PICTURE_W, PICTURE_H, ART_W, ART_H, ART_W, ART_H);
			tagX = x + 8 + PICTURE_W;
		}
		int tag = this.font.width(this.title) + 16;
		g.fill(tagX, y - 9, tagX + tag, y + 6, 0xFF1B3A35);
		g.outline(tagX, y - 9, tag, 15, 0xFF7FBFA0);
		g.text(this.font, this.title, tagX + 8, y - 5, Panel.AMBER, false);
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
