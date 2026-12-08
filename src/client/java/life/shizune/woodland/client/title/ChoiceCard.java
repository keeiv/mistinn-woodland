package life.shizune.woodland.client.title;

import life.shizune.woodland.client.screen.Lines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * A card for one choice when a valley is made, the same card Mistinn: Exile asks with: a dark panel that lifts and
 * lights its edge under the pointer, with a name, a smaller word beside it and what it is like.
 */
final class ChoiceCard extends AbstractButton {
	/** The colours of a card: its lit edge, its edge at rest, and its name when lit. */
	record Palette(int accent, int rest, int title) {
	}

	/** The gold of Exile's cards. */
	static final Palette GOLD = new Palette(0xD89A50, 0x6B5B3A, 0xF2CC80);
	/** The bell's green. */
	static final Palette VERDIGRIS = new Palette(0x6FBF9F, 0x3A6B5C, 0xB4E8D0);

	private final Component desc;
	private final Component tag;
	private final Palette palette;
	private final Runnable press;
	private float hover;
	private long last = System.nanoTime();

	ChoiceCard(final int x, final int y, final int width, final int height, final String key, final Palette palette, final Runnable press) {
		super(x, y, width, height, Component.translatable(key));
		this.desc = Component.translatable(key + ".desc");
		this.tag = Component.translatable(key + ".tag");
		this.palette = palette;
		this.press = press;
	}

	@Override
	public void onPress(final InputWithModifiers input) {
		this.press.run();
	}

	@Override
	protected void extractContents(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		long now = System.nanoTime();
		float dt = Math.min(0.1F, (now - this.last) / 1.0E9F);
		this.last = now;
		float target = this.isHoveredOrFocused() ? 1.0F : 0.0F;
		this.hover += (target - this.hover) * Math.min(1.0F, dt * 10.0F);
		float h = this.hover;
		int x = this.getX();
		int y = this.getY() - Math.round(3 * h);
		int w = this.getWidth();
		int ht = this.getHeight();
		g.fill(x, y, x + w, y + ht, 0xD8101418);
		int edge = (int) Mth.lerp(h, 0x5A, 0xFF) << 24 | (h > 0.5F ? this.palette.accent() : this.palette.rest());
		g.outline(x, y, w, ht, edge);
		g.fill(x, y, x + 3, y + ht, (int) (255 * h) << 24 | this.palette.accent());
		Font font = Minecraft.getInstance().font;
		int inset = w < 120 ? 7 : 12;
		g.text(font, this.getMessage(), x + inset, y + 11, h > 0.5F ? 0xFF000000 | this.palette.title() : 0xFFE4DED0, true);
		g.text(font, this.tag, x + inset, y + 22, 0xFF8E887C, false);
		int line = y + 39;
		for (String part : Lines.of(font, this.desc, w - 2 * inset)) {
			g.text(font, part, x + inset, line, 0xFFB8B0A0, false);
			line += 11;
		}
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
		output.add(NarratedElementType.HINT, this.desc);
	}
}
