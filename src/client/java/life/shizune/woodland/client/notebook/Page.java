package life.shizune.woodland.client.notebook;

import java.util.List;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.screen.Lines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** One opening of the notebook: a left and a right page, written in brown ink. */
abstract class Page {
	static final int INK = 0xFF3A2618;
	static final int SOFT = 0xFF6E4A30;
	static final int FAINT = 0xFFA08A64;
	static final int RUST = 0xFF97431F;
	static final int GREEN = 0xFF47704A;
	/** How much room a page has for writing, and where the right one begins, measured from the left one. */
	static final int WIDE = 135;
	static final int TALL = 174;
	static final int RIGHT = 152;

	/** Puts down what can be pressed; x and y are the left page's first free corner. */
	List<AbstractWidget> widgets(final int x, final int y) {
		return List.of();
	}

	abstract void draw(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY);

	/** A number that changes whenever what can be pressed does. */
	int state() {
		return 0;
	}

	/** A click on the paper itself; true if it meant something. */
	boolean click() {
		return false;
	}

	/** The wheel over the pages; true if it meant something. */
	boolean scroll(final int by) {
		return false;
	}

	static Identifier tex(final String name) {
		return Woodland.id("textures/gui/notebook/" + name + ".png");
	}

	static Font font() {
		return Minecraft.getInstance().font;
	}

	/** Writes something and returns the next free row. */
	static int write(final GuiGraphicsExtractor g, final Component words, final int x, final int y, final int width, final int colour) {
		int row = y;
		for (String part : Lines.of(font(), words, width)) {
			g.text(font(), part, x, row, colour, false);
			row += 10;
		}
		return row;
	}

	/** A heading with a thin line under it; returns the next free row. */
	static int heading(final GuiGraphicsExtractor g, final Component words, final int x, final int y) {
		g.text(font(), words, x, y, RUST, false);
		g.fill(x, y + 10, x + WIDE, y + 11, 0x506E4A30);
		return y + 15;
	}
}
