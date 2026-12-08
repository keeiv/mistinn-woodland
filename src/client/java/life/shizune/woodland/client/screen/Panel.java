package life.shizune.woodland.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The look every screen in the valley shares: a dark panel with a verdigris edge, and rows that light under the pointer. */
public final class Panel {
	public static final int TEXT = 0xFFEDE6D0;
	public static final int SOFT = 0xFF9FB8A8;
	public static final int DIM = 0xFF62786E;
	public static final int AMBER = 0xFFF4D58C;
	public static final int GREEN = 0xFF7FBFA0;

	private Panel() {
	}

	public static void draw(final GuiGraphicsExtractor g, final int x, final int y, final int w, final int h) {
		g.fill(x, y, x + w, y + h, 0xE60B1817);
		g.outline(x, y, w, h, 0xFF3F6B5E);
		g.fill(x + 3, y + 3, x + 9, y + 4, GREEN);
		g.fill(x + 3, y + 3, x + 4, y + 9, GREEN);
		g.fill(x + w - 9, y + h - 4, x + w - 3, y + h - 3, GREEN);
		g.fill(x + w - 4, y + h - 9, x + w - 3, y + h - 3, GREEN);
	}

	/** A row to press: an item if there is one, its words, and something at the right. */
	public static final class Row extends AbstractButton {
		private final ItemStack icon;
		private final Component right;
		private final Runnable press;

		public Row(final int x, final int y, final int width, final ItemStack icon, final Component words, final Component right, final Runnable press) {
			super(x, y, width, 18, words);
			this.icon = icon;
			this.right = right;
			this.press = press;
		}

		@Override
		public void onPress(final InputWithModifiers input) {
			this.press.run();
		}

		@Override
		protected void extractContents(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
			Font font = Minecraft.getInstance().font;
			boolean lit = this.active && this.isHoveredOrFocused();
			int x = this.getX();
			int y = this.getY();
			g.fill(x, y, x + this.getWidth(), y + this.getHeight() - 1, lit ? 0x603F6B5E : 0x28FFFFFF & 0x18FFFFFF);
			if (lit) {
				g.fill(x, y, x + 2, y + this.getHeight() - 1, AMBER);
			}
			int left = x + 6;
			if (!this.icon.isEmpty()) {
				g.item(this.icon, left - 2, y);
				left += 18;
			}
			g.text(font, this.getMessage(), left, y + 5, !this.active ? DIM : lit ? AMBER : TEXT, false);
			g.text(font, this.right, x + this.getWidth() - 5 - font.width(this.right), y + 5, this.active ? SOFT : DIM, false);
		}

		@Override
		protected void updateWidgetNarration(final NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}
}
