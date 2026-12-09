package life.shizune.woodland.client.screen;

import java.util.Arrays;
import life.shizune.woodland.guest.BellTune;
import life.shizune.woodland.guest.Music;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.WoodlandSounds;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Eight beats and five notes on a strip of paper: a press sets a note, another takes it away. */
public final class BellTuneScreen extends Screen {
	private static final int W = 270;
	private static final int H = 138;
	private static final int CELL = 18;
	private static final int BEAT = 7;
	private static final int NOTES = Music.PITCHES.length;
	private static final int PAPER = 0xFFEDE3C8;
	private static final int LINE = 0xFFC9B68E;

	private final char[] tune;
	private int playing = -1;

	public BellTuneScreen(final String now) {
		super(Component.translatable("screen.woodland.belltune"));
		this.tune = (now.length() == BellTune.LENGTH ? now : BellTune.NONE).toCharArray();
	}

	private int left() {
		return (this.width - W) / 2;
	}

	private int top() {
		return (this.height - H) / 2;
	}

	@Override
	protected void init() {
		int x = this.left() + 168;
		this.addRenderableWidget(new Panel.Row(x, this.top() + 26, 90, ItemStack.EMPTY, Component.translatable("screen.woodland.belltune.play"), Component.empty(), () -> this.playing = 0));
		this.addRenderableWidget(new Panel.Row(x, this.top() + 47, 90, ItemStack.EMPTY, Component.translatable("screen.woodland.belltune.clear"), Component.empty(),
			() -> Arrays.fill(this.tune, BellTune.REST)));
		this.addRenderableWidget(new Panel.Row(x, this.top() + 96, 90, ItemStack.EMPTY, Component.translatable("screen.woodland.belltune.give"), Component.empty(), () -> {
			ClientPlayNetworking.send(new Ask("belltune", new String(this.tune), 1));
			this.onClose();
		}));
	}

	private void strike(final char note) {
		if (note != BellTune.REST) {
			this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(WoodlandSounds.BELL, Music.PITCHES[note - '0'] * BellTune.HIGH, 0.5F));
		}
	}

	@Override
	public void tick() {
		if (this.playing >= 0) {
			if (this.playing % BEAT == 0) {
				this.strike(this.tune[this.playing / BEAT]);
			}
			this.playing = this.playing + 1 < BEAT * BellTune.LENGTH ? this.playing + 1 : -1;
		}
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		int beat = Mth.floor((event.x() - this.left() - 12) / CELL);
		int row = Mth.floor((event.y() - this.top() - 28) / CELL);
		if (beat < 0 || beat >= BellTune.LENGTH || row < 0 || row >= NOTES) {
			return super.mouseClicked(event, doubleClick);
		}
		char note = (char) ('0' + NOTES - 1 - row);
		this.tune[beat] = this.tune[beat] == note ? BellTune.REST : note;
		this.strike(this.tune[beat]);
		return true;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		int x = this.left();
		int y = this.top();
		Panel.draw(g, x, y, W, H);
		g.text(this.font, this.title, x + 12, y + 10, Panel.AMBER, false);
		int wide = CELL * BellTune.LENGTH;
		g.fill(x + 12, y + 28, x + 12 + wide, y + 28 + CELL * NOTES, PAPER);
		for (int row = 0; row < NOTES; row++) {
			g.fill(x + 12, y + 36 + row * CELL, x + 12 + wide, y + 37 + row * CELL, LINE);
		}
		for (int beat = 0; beat < BellTune.LENGTH; beat++) {
			int bx = x + 12 + beat * CELL;
			if (this.playing >= 0 && this.playing / BEAT == beat) {
				g.fill(bx, y + 28, bx + CELL, y + 28 + CELL * NOTES, 0x50E2B65A);
			}
			if (this.tune[beat] != BellTune.REST) {
				int ny = y + 28 + (NOTES - 1 - (this.tune[beat] - '0')) * CELL;
				int ink = TuneScreen.INKS[this.tune[beat] - '0'];
				g.fill(bx + 5, ny + 4, bx + 13, ny + 14, ink);
				g.fill(bx + 4, ny + 5, bx + 14, ny + 13, ink);
			}
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
