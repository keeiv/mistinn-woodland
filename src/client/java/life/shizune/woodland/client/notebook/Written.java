package life.shizune.woodland.client.notebook;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** Something to press that is written into a page of the notebook. */
final class Written extends AbstractButton {
	private final Runnable press;
	private final boolean row;

	Written(final int x, final int y, final int width, final Component words, final Runnable press) {
		this(x, y, width, words, false, press);
	}

	private Written(final int x, final int y, final int width, final Component words, final boolean row, final Runnable press) {
		super(x, y, width, 14, words);
		this.press = press;
		this.row = row;
	}

	/** One line of a list: written from the left, with dots where the rest does not fit. */
	static Written row(final int x, final int y, final int width, final String words, final Runnable press) {
		String fits = Page.font().plainSubstrByWidth(words, width - 8);
		String all = fits.length() < words.length() ? Page.font().plainSubstrByWidth(words, width - 8 - Page.font().width("…")).stripTrailing() + "…" : words;
		return new Written(x, y, width, Component.literal(all), true, press);
	}

	@Override
	public void onPress(final InputWithModifiers input) {
		this.press.run();
	}

	@Override
	protected void extractContents(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		boolean lit = this.active && this.isHoveredOrFocused();
		int x = this.getX();
		int y = this.getY();
		int words = Page.font().width(this.getMessage());
		if (this.row) {
			g.fill(x, y + this.getHeight() - 1, x + this.getWidth(), y + this.getHeight(), lit ? Page.RUST : 0x306E4A30);
		} else {
			g.fill(x, y, x + this.getWidth(), y + this.getHeight(), lit ? 0x4097431F : 0x206E4A30);
			g.outline(x, y, this.getWidth(), this.getHeight(), lit ? Page.RUST : 0x706E4A30);
		}
		g.text(Page.font(), this.getMessage(), this.row ? x + 2 : x + (this.getWidth() - words) / 2, y + 3, !this.active ? Page.FAINT : lit ? Page.RUST : Page.INK, false);
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
