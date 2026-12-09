package life.shizune.woodland.client.film;

import java.util.List;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.screen.Lines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * The screen up while the opening plays, as Exile's is for a fight's: it takes the player's hands off the game, draws
 * the black bars, the cards at the lower left and the words under the picture, and ends the opening early on Esc.
 */
public final class OpeningFilmScreen extends Screen {
	/** Height of each black bar when fully in, as a share of the screen. */
	private static final float BAR = 0.11F;
	private static final int AMBER = 0xF4D58C;
	private static final int CREAM = 0xEDE6D0;
	private static final int SOFT = 0xA9C4B4;
	private static final int WORDMARK_H = 120;
	private static final int WORDMARK_ZH_W = 516;
	private static final int WORDMARK_EN_W = 696;

	private final OpeningFilm film;

	OpeningFilmScreen(final OpeningFilm film) {
		super(Component.empty());
		this.film = film;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		this.film.end(Minecraft.getInstance(), true);
	}

	@Override
	public void removed() {
		// closed by anything but its own end: the opening is skipped, never left half played
		this.film.end(Minecraft.getInstance(), true, false);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		// the world shows through: no blur, no dimming
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float time = this.film.time(partial);
		int bar = Math.round(this.height * BAR * this.film.bars(partial));
		g.fill(0, 0, this.width, bar, 0xFF000000);
		g.fill(0, this.height - bar, this.width, this.height, 0xFF000000);
		for (OpeningFilm.Card card : this.film.cards) {
			if (time >= card.from() && time <= card.to()) {
				float in = Mth.clamp((time - card.from()) / 10.0F, 0.0F, 1.0F);
				float out = Mth.clamp((card.to() - time) / 12.0F, 0.0F, 1.0F);
				this.card(g, card, in, Math.min(in, out), bar);
			}
		}
		this.words(g, time, bar);
		int dark = (int) (this.film.dark(partial) * 255.0F);
		if (dark > 0) {
			g.fill(0, 0, this.width, this.height, dark << 24 | 0x040C0C);
		}
		if (time > 40.0F && time < this.film.length - 40.0F) {
			Component hint = Component.translatable("film.woodland.skip");
			g.text(this.font, hint, this.width - this.font.width(hint) - 8, (bar - 8) / 2, 0x66FFFFFF, false);
		}
	}

	/** The arrival's line for this shot, in the lower bar, as words under a film are. */
	private void words(final GuiGraphicsExtractor g, final float time, final int bar) {
		if (this.film.lines.isEmpty()) {
			return;
		}
		int a = (int) (this.film.lineAlpha(time) * 255.0F);
		if (a < 4) {
			return;
		}
		Component line = this.film.lines.get(this.film.line(time));
		List<String> parts = Lines.of(this.font, line, Math.min(this.width - 40, 360));
		if (parts.size() > 2) {
			// a long line is let out wider rather than spill out of the bar
			parts = Lines.of(this.font, line, Math.min(this.width - 40, 520));
		}
		int y = Math.min(this.height - bar / 2 - parts.size() * 11 / 2, this.height - 2 - parts.size() * 11);
		for (String part : parts) {
			g.centeredText(this.font, part, this.width / 2, y, a << 24 | CREAM);
			y += 11;
		}
	}

	/** A card: the wordmark with what the forest remembers under it, or a place's name with a rule drawn out under it. */
	private void card(final GuiGraphicsExtractor g, final OpeningFilm.Card card, final float in, final float alpha, final int bar) {
		int a = Math.max(4, (int) (alpha * 255.0F));
		float ease = 1.0F - (1.0F - in) * (1.0F - in) * (1.0F - in);
		int x = this.width / 10;
		if (card.wordmark()) {
			boolean english = this.minecraft.getLanguageManager().getSelected().startsWith("en");
			Identifier mark = Woodland.id("textures/gui/title/" + (english ? "wordmark_en" : "wordmark_zh") + ".png");
			int textureW = english ? WORDMARK_EN_W : WORDMARK_ZH_W;
			float scale = Math.min(150.0F / WORDMARK_ZH_W * 1.4F, this.width * 0.4F / textureW);
			int w = Math.round(textureW * scale);
			int h = Math.round(WORDMARK_H * scale);
			int y = this.height - bar - 28 - h;
			g.blit(RenderPipelines.GUI_TEXTURED, mark, x - Math.round((1.0F - ease) * 18.0F), y, 0.0F, 0.0F, w, h, textureW, WORDMARK_H, textureW, WORDMARK_H,
				a << 24 | 0xFFFFFF);
			g.fill(x, y + h + 4, x + Math.round((w + 12) * ease), y + h + 5, a << 24 | AMBER);
			g.text(this.font, Component.translatable("title.woodland.under"), x, y + h + 9, a << 24 | SOFT, true);
			return;
		}
		float scale = 2.0F;
		Component text = Component.translatable(card.key());
		int wide = Math.round(this.font.width(text) * scale);
		int y = this.height - bar - 34 - Math.round(9 * scale);
		g.pose().pushMatrix();
		g.pose().translate(x - (1.0F - ease) * 18.0F, y);
		g.pose().scale(scale, scale);
		g.text(this.font, text, 0, 0, a << 24 | CREAM, true);
		g.pose().popMatrix();
		int under = y + Math.round(9 * scale) + 3;
		g.fill(x, under, x + Math.round((wide + 24) * ease), under + 1, a << 24 | AMBER);
		g.text(this.font, Component.translatable(card.key() + ".under"), x, under + 5, a << 24 | SOFT, true);
	}
}
