package life.shizune.woodland.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Arrays;
import java.util.List;
import life.shizune.woodland.guest.Music;
import life.shizune.woodland.guest.Song;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

/**
 * Five pads and the keys one to five. With the drummer: it plays, one gives it back, a little longer every time, and a
 * slip only means hearing it again. With the flute in hand: whatever one likes, and beside it the songs one knows.
 */
public final class TuneScreen extends Screen {
	private static final int W = 250;
	private static final int H = 92;
	private static final int PAD = 40;
	private static final int BEAT = 9;
	private static final int FIRST = 3;
	private static final int[] INKS = {0xFFD9825B, 0xFFE8C46A, 0xFF8FC98A, 0xFF7FB6C9, 0xFFB79AD6};

	private final String about;
	private final String notes;
	private final int[] glow = new int[INKS.length];
	private int reach = FIRST;
	private int given;
	/** Counts up while the drummer plays; below nought it waits. */
	private int clock = -20;
	private boolean mine;
	private boolean slipped;
	private boolean done;

	public TuneScreen(final String about, final List<String> options) {
		super(Component.translatable(about.isEmpty() || about.equals("flute") ? "screen.woodland.tune." + (about.isEmpty() ? "any" : "flute") : "song.woodland." + about));
		this.about = about;
		this.notes = options.isEmpty() ? "" : options.getFirst();
		this.mine = this.notes.isEmpty();
	}

	private boolean free() {
		return this.notes.isEmpty();
	}

	private int left() {
		return (this.width - W) / 2;
	}

	private int top() {
		return this.height - H - 30;
	}

	private void sound(final int pad) {
		this.glow[pad] = BEAT - 2;
		this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(WoodlandSounds.FLUTE, Music.PITCHES[pad], 0.7F));
	}

	@Override
	public void tick() {
		for (int i = 0; i < this.glow.length; i++) {
			this.glow[i] = Math.max(0, this.glow[i] - 1);
		}
		if (this.free() || this.mine) {
			return;
		}
		if (++this.clock < 0) {
			return;
		}
		if (this.done) {
			ClientPlayNetworking.send(new Ask("tuned", "patter", 1));
			this.onClose();
			return;
		}
		if (this.clock % BEAT == 0) {
			int at = this.clock / BEAT;
			if (at < this.reach) {
				this.sound(this.notes.charAt(at) - '0');
			} else {
				this.mine = true;
				this.slipped = false;
				this.given = 0;
			}
		}
	}

	/** One pad is played. */
	public void play(final int pad) {
		if (!this.mine) {
			return;
		}
		this.sound(pad);
		if (this.free()) {
			ClientPlayNetworking.send(new Ask("note", "", pad + 1));
			return;
		}
		if (this.notes.charAt(this.given) - '0' != pad) {
			this.slipped = true;
			this.mine = false;
			this.clock = -24;
		} else if (++this.given == this.reach) {
			this.done = this.reach == this.notes.length();
			this.reach = Math.min(this.notes.length(), this.reach + 1);
			this.mine = false;
			this.clock = -22;
		}
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		int pad = event.key() - InputConstants.KEY_1;
		if (pad >= 0 && pad < INKS.length) {
			this.play(pad);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		for (int i = 0; i < INKS.length; i++) {
			int x = this.padX(i);
			if (event.x() >= x && event.x() < x + PAD && event.y() >= this.padY() && event.y() < this.padY() + PAD) {
				this.play(i);
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private int padX(final int pad) {
		return this.left() + 17 + pad * (PAD + 4);
	}

	private int padY() {
		return this.top() + 38;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		int x = this.left();
		int y = this.top();
		Panel.draw(g, x, y, W, H);
		g.text(this.font, this.title, x + 14, y + 9, Panel.AMBER, false);
		Component now = Component.translatable("screen.woodland.tune." + (this.free() ? "play" : this.slipped ? "slip" : this.done ? "done" : this.mine ? "yours" : "listen"));
		g.text(this.font, now, x + 14, y + 22, Panel.SOFT, false);
		if (!this.free()) {
			for (int i = 0; i < this.notes.length(); i++) {
				int dot = x + W - 16 - (this.notes.length() - i) * 9;
				g.fill(dot, y + 11, dot + 5, y + 16, this.mine && i < this.given ? Panel.AMBER : i < this.reach ? Panel.GREEN : 0xFF2C4A42);
			}
		}
		for (int i = 0; i < INKS.length; i++) {
			int px = this.padX(i);
			int py = this.padY();
			boolean lit = this.glow[i] > 0;
			int ink = lit ? ARGB.srgbLerp(0.45F, INKS[i], 0xFFFFFFFF) : ARGB.srgbLerp(this.mine ? 0.25F : 0.55F, INKS[i], 0xFF0B1817);
			// a drop, cut off at the corners
			g.fill(px + 3, py, px + PAD - 3, py + PAD, ink);
			g.fill(px, py + 3, px + PAD, py + PAD - 3, ink);
			g.fill(px + 6, py + 5, px + 16, py + 8, ARGB.srgbLerp(0.3F, ink, 0xFFFFFFFF));
			g.text(this.font, String.valueOf(i + 1), px + PAD / 2 - 2, py + PAD - 14, 0xFF14231F, false);
		}
		if (this.free()) {
			this.songs(g, x, y);
		}
	}

	/** The songs one knows, above the pads, as the numbers to play. */
	private void songs(final GuiGraphicsExtractor g, final int x, final int y) {
		List<Song> known = Arrays.stream(Song.values()).filter(s -> s.known(Valley.of(this.minecraft.player))).toList();
		if (known.isEmpty()) {
			return;
		}
		int top = y - 12 - known.size() * 13;
		Panel.draw(g, x, top, W, known.size() * 13 + 8);
		int row = top + 6;
		for (Song song : known) {
			g.text(this.font, Component.translatable("song.woodland." + song.id()), x + 14, row, Panel.TEXT, false);
			for (int i = 0; i < song.notes.length(); i++) {
				int pad = song.notes.charAt(i) - '0';
				g.text(this.font, String.valueOf(pad + 1), x + W - 90 + i * 13, row, INKS[pad], false);
			}
			row += 13;
		}
	}
}
