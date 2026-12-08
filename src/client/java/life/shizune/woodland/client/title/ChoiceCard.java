package life.shizune.woodland.client.title;

import life.shizune.woodland.client.screen.Lines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A way to stay, carved on a large wooden board: a woodcut, its name and what it is like. The board lifts under the pointer. */
final class ChoiceCard extends AbstractButton {
	private static final int INK = 0xFF33261A;
	private static final int INK_SOFT = 0xFF5E4A30;

	private final Component desc;
	private final Identifier icon;
	private final int line;
	private final Runnable press;
	private float hover;
	private long last = System.nanoTime();

	/** A board with its name, what it is like, the name of its woodcut and the colour (0xRRGGBB) that lights along its foot. */
	ChoiceCard(final int x, final int y, final int width, final int height, final Component title, final Component desc, final String icon, final int line,
		final Runnable press) {
		super(x, y, width, height, title);
		this.desc = desc;
		this.icon = Plaque.tex("icon_" + icon);
		this.line = line;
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
		g.fill(x + 5, y + 7 + Math.round(3 * h), x + w + 5, y + ht + 7 + Math.round(3 * h), 0x70040C0C);
		g.fill(x, y + ht, x + w, y + ht + 4, 0xFF3A2A1C);
		Plaque.face(g, x, y, w, ht, 0xFFFFFFFF);
		g.blit(RenderPipelines.GUI_TEXTURED, this.icon, x + w - 50, y + ht - 50, 0.0F, 0.0F, 40, 40, 40, 40, 40, 40, (int) (0x50 + 0x60 * h) << 24 | 0xFFFFFF);
		Font font = Minecraft.getInstance().font;
		int inset = w < 120 ? 9 : 13;
		float scale = font.width(this.getMessage()) * 2 <= w - 2 * inset ? 2.0F : 1.0F;
		g.pose().pushMatrix();
		g.pose().translate(x + inset, y + 12);
		g.pose().scale(scale, scale);
		g.text(font, this.getMessage(), 0, 0, INK, false);
		g.pose().popMatrix();
		int lineY = y + 18 + Math.round(9 * scale);
		for (String part : Lines.of(font, this.desc, w - 2 * inset)) {
			g.text(font, part, x + inset, lineY, INK_SOFT, false);
			lineY += 11;
		}
		g.fill(x + 5, y + ht - 5, x + 5 + Math.round((w - 10) * h), y + ht - 3, (int) (255 * h) << 24 | this.line);
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
		output.add(NarratedElementType.HINT, this.desc);
	}
}
