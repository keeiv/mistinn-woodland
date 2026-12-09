package life.shizune.woodland.client.title;

import java.util.List;
import life.shizune.woodland.Woodland;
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
import net.minecraft.util.Mth;
import org.joml.Vector2f;
import org.jspecify.annotations.Nullable;

/**
 * One of the title screen's wooden plaques: a thick planed board with a bark edge, a faint woodcut of what it opens, the
 * name somebody carved on it and, small, what the game would call it. It lives in the space of the whole cluster, which
 * is turned into the screen, so the screen draws it ({@link #draw}) and the pointer is taken into that space first.
 * Under the pointer it swings a little towards the one looking.
 */
public final class Plaque extends AbstractButton {
	/** Where a point of the screen falls among the plaques. */
	public interface Space {
		Vector2f toLocal(double x, double y);
	}

	/** How a plaque is made: the large one, a plain one, one rubbed with moss, or one with the clearing painted on it. */
	public enum Kind {
		LARGE,
		PLAIN,
		MOSS,
		PAINTED
	}

	/** What a plaque says: its key (the small words are under the same key with {@code .sub}), its woodcut and its make. */
	public record Words(String key, @Nullable String icon, Kind kind) {
	}

	private static final Identifier FACE = tex("tile_wood");
	private static final Identifier SIDE = tex("tile_side");
	private static final int FACE_SIZE = 48;
	private static final int FACE_BORDER = 6;
	private static final int DEPTH = 4;
	private static final int RISE = 3;
	/** The height from which a board has room for the small words under its name. */
	private static final int TALL = 40;
	private static final int INK = 0xFF33261A;
	private static final int INK_SOFT = 0xFF75603F;
	private static final int CREAM = 0xFFF6EED6;
	private static final int MOSS = 0xFF7FA070;
	private static final int AMBER = 0xFFE0913A;
	private static final int OFF = 0xFFB4A88C;

	private final Words words;
	private final Component under;
	private final Space space;
	private final Runnable action;
	private float hover;
	private long last = System.nanoTime();

	public Plaque(final int x, final int y, final int width, final int height, final Words words, final Space space, final Runnable action) {
		super(x, y, width, height, Component.translatable(words.key()));
		this.words = words;
		this.under = Component.translatable(words.key() + ".sub");
		this.space = space;
		this.action = action;
	}

	/**
	 * The straw cords plaques hang by, drawn in the plaques' own space: two from {@code above} over the top row to each of
	 * the first row, and on to the rows under it, {@code gap} apart.
	 */
	static void cords(final GuiGraphicsExtractor g, final List<Plaque> plaques, final int above, final int gap) {
		for (Plaque plaque : plaques) {
			int from = plaque.getY() == 0 ? -above : plaque.getY() - gap - 2;
			for (int x : new int[] {plaque.getX() + 14, plaque.getX() + plaque.getWidth() - 22}) {
				for (int y = plaque.getY() + 3; y > from; y -= 32) {
					int part = Math.min(32, y - from);
					g.blit(RenderPipelines.GUI_TEXTURED, tex("cord"), x, y - part, 0.0F, 64.0F - part * 2, 8, part, 16, part * 2, 16, 64);
				}
			}
		}
	}

	static Identifier tex(final String name) {
		return Woodland.id("textures/gui/title/" + name + ".png");
	}

	/** The key of the plaque's name (for tests). */
	public String key() {
		return this.words.key();
	}

	@Override
	public void onPress(final InputWithModifiers input) {
		this.action.run();
	}

	@Override
	public boolean isMouseOver(final double mouseX, final double mouseY) {
		Vector2f local = this.space.toLocal(mouseX, mouseY);
		return this.active && this.visible && local.x >= this.getX() && local.y >= this.getY() && local.x < this.getX() + this.getWidth()
			&& local.y < this.getY() + this.getHeight();
	}

	/** Drawn by the screen, among the other plaques. */
	@Override
	protected void extractContents(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
	}

	/** Draws the plaque, the pose already turned into the cluster's space; the pointer is still the screen's. */
	public void draw(final GuiGraphicsExtractor g, final double mouseX, final double mouseY) {
		long now = System.nanoTime();
		float dt = Math.min(0.1F, (now - this.last) / 1.0E9F);
		this.last = now;
		float target = this.isMouseOver(mouseX, mouseY) || this.isFocused() ? 1.0F : 0.0F;
		this.hover += (target - this.hover) * Math.min(1.0F, dt * (target > this.hover ? 12.0F : 5.0F));
		float h = this.hover;
		int rise = Math.round(RISE * h);
		int x = this.getX() - rise;
		int y = this.getY() - rise;
		int w = this.getWidth();
		int ht = this.getHeight();
		boolean painted = this.words.kind() == Kind.PAINTED;
		boolean moss = this.words.kind() == Kind.MOSS;
		int shadow = DEPTH + 2 + rise * 2;
		g.fill(x + shadow, y + shadow, x + w + shadow, y + ht + shadow, (int) (0x58 + 0x30 * h) << 24 | 0x040C0C);
		g.blit(RenderPipelines.GUI_TEXTURED, SIDE, x + w, y + DEPTH, 0.0F, 0.0F, DEPTH, ht, 8, 48, 8, 48);
		g.fill(x + DEPTH, y + ht, x + w, y + ht + DEPTH, 0xFF3A2A1C);
		face(g, x, y, w, ht, !this.active ? OFF : moss ? MOSS : 0xFFFFFFFF);
		if (painted) {
			WoodBackdrop.picture(g, x + 5, y + 5, w - 10, ht - 10);
			g.fillGradient(x + 5, y + ht / 3, x + w - 5, y + ht - 5, 0x00081414, 0xE0081414);
		}
		if (this.words.icon() != null) {
			int size = Math.min(ht - 10, 64);
			// fainter where the name runs over it
			boolean crowded = 12 + Minecraft.getInstance().font.width(this.getMessage()) * this.scale() > w - size - 9;
			g.blit(RenderPipelines.GUI_TEXTURED, tex("icon_" + this.words.icon()), x + w - size - 9, y + (ht - size) / 2, 0.0F, 0.0F, size, size, 40, 40, 40, 40,
				(int) ((crowded ? 0x22 : 0x3C) + 0x58 * h * (crowded ? 0.4F : 1.0F)) << 24 | 0xFFFFFF);
		}
		this.write(g, x, y, painted || moss);
		if (h > 0.02F) {
			// lamplight along the foot of the board
			g.fill(x + 5, y + ht - 5, x + 5 + Math.round((w - 10) * h), y + ht - 3, (int) (255 * h) << 24 | AMBER & 0xFFFFFF);
		}
	}

	/** How large the name is carved: as large as the make allows, and no wider than the board. */
	private float scale() {
		float most = this.words.kind() == Kind.LARGE && this.getHeight() >= 56 ? 3.0F : this.getHeight() >= TALL ? 2.0F : 1.0F;
		float scale = Math.min(most, (this.getWidth() - 18.0F) / Minecraft.getInstance().font.width(this.getMessage()));
		if (scale < most) {
			// whole pixels of the screen for each pixel of a letter
			float gui = Minecraft.getInstance().getWindow().getGuiScale();
			scale = Math.max(1.0F, Math.max(1, Mth.floor(scale * gui)) / gui);
		}
		return scale;
	}

	private void write(final GuiGraphicsExtractor g, final int x, final int y, final boolean onDark) {
		Font font = Minecraft.getInstance().font;
		int w = this.getWidth();
		int ht = this.getHeight();
		int ink = !this.active ? INK_SOFT : onDark ? CREAM : INK;
		int soft = onDark ? 0xFFE4E8CC : INK_SOFT;
		boolean tall = ht >= TALL;
		float scale = this.scale();
		int nameY = tall ? y + ht - 20 - Math.round(9 * scale) : y + (ht - 8) / 2;
		g.pose().pushMatrix();
		g.pose().translate(x + 10, nameY);
		g.pose().scale(scale, scale);
		g.text(font, this.getMessage(), 0, 0, ink, false);
		g.pose().popMatrix();
		if (tall) {
			g.text(font, this.under, x + 10, y + ht - 17, soft, false);
		} else if (Math.round(font.width(this.getMessage()) * scale) + font.width(this.under) + 34 + ht <= w) {
			// the name is drawn larger than the font's own size: it is measured as drawn
			// left of the woodcut
			g.text(font, this.under, x + w - 12 - ht - font.width(this.under), nameY, soft, false);
		}
	}

	/** The wooden face stretched over a board, its edge kept whole, tinted. */
	static void face(final GuiGraphicsExtractor g, final int x, final int y, final int w, final int h, final int tint) {
		int b = FACE_BORDER;
		int[] xs = {x, x + b, x + w - b, x + w};
		int[] ys = {y, y + b, y + h - b, y + h};
		int[] cut = {0, b, FACE_SIZE - b, FACE_SIZE};
		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 3; j++) {
				g.blit(RenderPipelines.GUI_TEXTURED, FACE, xs[i], ys[j], cut[i], cut[j], xs[i + 1] - xs[i], ys[j + 1] - ys[j], cut[i + 1] - cut[i], cut[j + 1] - cut[j],
					FACE_SIZE, FACE_SIZE, tint);
			}
		}
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
		output.add(NarratedElementType.HINT, this.under);
	}
}
