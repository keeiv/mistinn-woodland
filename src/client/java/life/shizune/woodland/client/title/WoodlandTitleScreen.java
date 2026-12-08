package life.shizune.woodland.client.title;

import life.shizune.woodland.Woodland;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The title screen of 霧宿：森語: the clearing at dusk, the name written large in the mist on the left, and the menu under
 * it. It is a {@link TitleScreen} (other mods and the game test look for one) that keeps none of the vanilla parts.
 */
public final class WoodlandTitleScreen extends TitleScreen {
	private static final int EDGE = 26;
	private static final float FADE_SECONDS = 1.4F;

	private final long opened = System.nanoTime();

	public WoodlandTitleScreen() {
		super(false, new NoLogo());
	}

	/** The vanilla logo is replaced by the name in the mist. */
	private static final class NoLogo extends LogoRenderer {
		NoLogo() {
			super(true);
		}

		@Override
		public void extractRenderState(final GuiGraphicsExtractor graphics, final int width, final float alpha) {
		}
	}

	@Override
	protected void init() {
		int y = Math.max(96, this.height / 2 - 18);
		// closer together on a small window, so the last one stays clear of the line at the foot
		int step = Math.min(22, (this.height - y - 34) / 5);
		this.entry(y, "menu.woodland.valley", () -> this.minecraft.gui.setScreen(new SelectWorldScreen(this)));
		this.entry(y + step, "menu.woodland.new", () -> this.minecraft.gui.setScreen(new ModeSelectScreen(this)));
		this.entry(y + 2 * step, "menu.multiplayer", () -> this.minecraft.gui.setScreen(new JoinMultiplayerScreen(this))).active = this.minecraft.allowsMultiplayer();
		this.entry(y + 3 * step, "menu.options", () -> this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options)));
		this.entry(y + 4 * step, "options.language", () -> this.minecraft.gui.setScreen(new LanguageSelectScreen(this, this.minecraft.options, this.minecraft.getLanguageManager())));
		this.entry(y + 5 * step, "menu.quit", this.minecraft::stop);
	}

	private MenuButton entry(final int y, final String key, final Runnable action) {
		return this.addRenderableWidget(new MenuButton(EDGE - 10, y, 150, Component.translatable(key), action));
	}

	@Override
	protected void extractPanorama(final GuiGraphicsExtractor g, final float a) {
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		WoodBackdrop.draw(g, this.width, this.height, mouseX, mouseY);
		shade(g, this.height, Math.min(this.width / 2, 260));
	}

	/** Darkens the left side, fading out to the right, so words can be read on it. */
	static void shade(final GuiGraphicsExtractor g, final int height, final int width) {
		g.pose().pushMatrix();
		g.pose().translate(0.0F, height);
		g.pose().rotate((float) (-Math.PI / 2));
		g.fillGradient(0, 0, height, width, 0xC0081414, 0x00081414);
		g.pose().popMatrix();
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		Component name = Component.translatable("title.woodland.name");
		Component under = Component.translatable("title.woodland.under");
		float scale = Math.min(3.0F, (this.width - 2.0F * EDGE) / this.font.width(name));
		int top = Math.max(20, this.height / 2 - 86);
		g.pose().pushMatrix();
		g.pose().translate(EDGE, top);
		g.pose().scale(scale, scale);
		g.text(this.font, name, 0, 0, 0xFFEDE6D0, true);
		g.pose().popMatrix();
		g.fill(EDGE, top + Math.round(10 * scale), EDGE + 42, top + Math.round(10 * scale) + 1, 0xFF7FBFA0);
		g.text(this.font, under, EDGE, top + Math.round(10 * scale) + 7, 0xFF9FC4B0, false);
		String version = FabricLoader.getInstance().getModContainer(Woodland.ID).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
		g.text(this.font, version, this.width - this.font.width(version) - 6, this.height - 12, 0xFF6F8F84, false);
		float dark = 1.0F - Mth.clamp((System.nanoTime() - this.opened) / 1.0E9F / FADE_SECONDS, 0.0F, 1.0F);
		if (dark > 0.0F) {
			g.fill(0, 0, this.width, this.height, (int) (255 * dark) << 24);
		}
	}

	/** Whether a screen is the plain title screen this one takes the place of. */
	public static boolean replaces(final Screen screen) {
		return screen.getClass() == TitleScreen.class;
	}
}
