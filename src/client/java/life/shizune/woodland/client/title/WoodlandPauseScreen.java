package life.shizune.woodland.client.title;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.Notices;
import life.shizune.woodland.client.notebook.Goals;
import life.shizune.woodland.client.notebook.NotebookScreen;
import life.shizune.woodland.client.screen.Lines;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/**
 * The valley's own pause menu, made like its title screen and like the station's frame in Exile: the paused world behind,
 * the mist drifting along its foot, the line along the top, plaques hung on straw cords for what can be done, and on the
 * left the day it is and what there is to do next.
 */
public final class WoodlandPauseScreen extends PauseScreen {
	private static final int BAR = TopBar.HEIGHT;
	private static final int EDGE = TopBar.EDGE;
	private static final int GAP = 8;
	private static final int WORDMARK_H = 120;
	private static final int WORDMARK_ZH_W = 516;
	private static final int WORDMARK_EN_W = 696;
	/** How far the plaques lean, their right side a little higher, and how much a breath of wind moves them. */
	private static final float LEAN = -0.05F;
	private static final float WIND = 0.003F;
	/** How long the mist takes to come up after the menu opens. */
	private static final float RISE_SECONDS = 0.8F;
	/** At most this many things to do are written down. */
	private static final int MOST = 4;
	private static final int AMBER = 0xFFF4D58C;
	private static final int CREAM = 0xFFEDE6D0;
	private static final int SOFT = 0xFFA9C4B4;

	private final long opened = System.nanoTime();
	private final List<Plaque> plaques = new ArrayList<>();
	private final Matrix3x2f cluster = new Matrix3x2f();
	private final Matrix3x2f inverse = new Matrix3x2f();
	private int clusterX;
	private int clusterY;
	private int clusterW;
	/** The last plaque, which goes quiet once pressed. */
	private Plaque home;

	public WoodlandPauseScreen() {
		super(true);
	}

	/** Whether this takes the place of a screen about to be opened: the pause menu with its buttons, in a valley. */
	public static boolean replaces(final Screen screen) {
		Minecraft mc = Minecraft.getInstance();
		return screen.getClass() == PauseScreen.class && ((PauseScreen) screen).showsPauseMenu() && mc.level != null && Valley.of(mc.level).has("made");
	}

	/** The plaques (for tests). */
	public List<Plaque> plaques() {
		return List.copyOf(this.plaques);
	}

	private float seconds() {
		return (System.nanoTime() - this.opened) / 1.0E9F;
	}

	@Override
	protected void init() {
		this.plaques.clear();
		int w = Mth.clamp(this.width * 38 / 100, 180, 290);
		this.clusterW = w;
		this.clusterX = this.width - w - EDGE - 6;
		this.clusterY = BAR + 16 + Mth.ceil(-LEAN * w * 0.5F);
		int room = this.height - 20 - this.clusterY;
		int first = Mth.clamp(Math.round(room * 0.3F), 38, 84);
		int row = Mth.clamp((room - first - 3 * GAP) / 3, 24, 54);
		this.plaque(0, 0, w, first, new Plaque.Words("pause.woodland.back", "valley", Plaque.Kind.LARGE), this::back);
		int y = first + GAP;
		int half = (w - GAP) / 2;
		this.hang(0, y, half, row, new Plaque.Words("pause.woodland.notebook", "book", Plaque.Kind.PLAIN), NotebookScreen::new);
		this.hang(half + GAP, y, w - half - GAP, row, new Plaque.Words("pause.woodland.world", "friends", Plaque.Kind.PLAIN),
			() -> new WorldOptionsScreen(this, this.minecraft.level));
		y += row + GAP;
		boolean mods = FabricLoader.getInstance().isModLoaded("modmenu");
		int options = mods ? half : w;
		this.hang(0, y, options, row, new Plaque.Words("menu.woodland.options", "options", Plaque.Kind.MOSS), () -> new OptionsScreen(this, this.minecraft.options));
		if (mods) {
			this.hang(half + GAP, y, w - half - GAP, row, new Plaque.Words("menu.woodland.mods", "mods", Plaque.Kind.PLAIN), this::modList);
		}
		y += row + GAP;
		this.home = this.plaque(0, y, w, row, new Plaque.Words("pause.woodland.home", "quit", Plaque.Kind.PLAIN), this::home);
		this.lean();
	}

	/** Back to the valley, as the plain menu's first button does. */
	private void back() {
		this.minecraft.gui.setScreen(null);
		this.minecraft.mouseHandler.grabMouse();
	}

	/** Saves and leaves (or leaves the server), as the plain menu's last button does, once any unsent report is seen to. */
	private void home() {
		this.home.active = false;
		this.minecraft.getReportingContext().draftReportHandled(this.minecraft, this, () -> this.minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE), true);
	}

	/** Mod Menu's list, opened without a compile-time dependency on it; this screen again if that fails. */
	private Screen modList() {
		try {
			return (Screen) Class.forName("com.terraformersmc.modmenu.gui.ModsScreen").getConstructor(Screen.class).newInstance(this);
		} catch (ReflectiveOperationException | ClassCastException error) {
			Woodland.LOGGER.warn("Could not open the mod list", error);
			return this;
		}
	}

	private void hang(final int x, final int y, final int w, final int h, final Plaque.Words words, final Supplier<Screen> opens) {
		this.plaque(x, y, w, h, words, () -> this.minecraft.gui.setScreen(opens.get()));
	}

	private Plaque plaque(final int x, final int y, final int w, final int h, final Plaque.Words words, final Runnable action) {
		Plaque plaque = new Plaque(x, y, w, h, words, this::toLocal, action);
		this.plaques.add(plaque);
		return this.addWidget(plaque);
	}

	private Vector2f toLocal(final double x, final double y) {
		return this.inverse.transformPosition((float) x, (float) y, new Vector2f());
	}

	/** Sets the plaques' lean as it is now, with a breath of wind in it. */
	private void lean() {
		float k = LEAN + WIND * Mth.sin(this.seconds() * 0.9F);
		this.cluster.identity().translate(this.clusterX, this.clusterY - k * this.clusterW * 0.5F).mul(new Matrix3x2f(1.0F, k, 0.0F, 1.0F, 0.0F, 0.0F));
		this.cluster.invert(this.inverse);
	}

	// ── Drawing ────────────────────────────────────────────────────

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(g, mouseX, mouseY, a);
		g.fillGradient(0, 0, this.width, 64, 0xA0081414, 0x00081414);
		g.fillGradient(0, this.height - 90, this.width, this.height, 0x00081414, 0xA0081414);
		WoodBackdrop.mist(g, this.width, this.height, Math.min(1.0F, this.seconds() / RISE_SECONDS));
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		this.lean();
		super.extractRenderState(g, mouseX, mouseY, a);
		g.enableScissor(0, BAR, this.width, this.height);
		g.pose().pushMatrix();
		g.pose().mul(this.cluster);
		Plaque.cords(g, this.plaques, this.clusterY + 40, GAP);
		for (Plaque plaque : this.plaques) {
			plaque.draw(g, mouseX, mouseY);
		}
		g.pose().popMatrix();
		g.disableScissor();
		TopBar.draw(g, this.font, this.width, Component.translatable("pause.woodland.place"), Component.empty());
		this.left(g);
	}

	/** The day it is in the valley, as the corner of the screen tells it. */
	private Component today() {
		if (this.minecraft.level == null) {
			return Component.empty();
		}
		Ledger valley = Valley.of(this.minecraft.level);
		String season = Almanac.season(this.minecraft.level).name().toLowerCase(Locale.ROOT);
		Component day = valley.has(Valley.OWN_CLOCK) ? Component.translatable("season.woodland." + season)
			: Component.translatable("hud.woodland.day", Component.translatable("season.woodland." + season), Almanac.dayOfSeason(this.minecraft.level));
		return Component.translatable("pause.woodland.today", day, Almanac.written(this.minecraft.level));
	}

	/** The wordmark, small, and under it the day it is and what there is to do next. */
	private void left(final GuiGraphicsExtractor g) {
		boolean english = this.minecraft.getLanguageManager().getSelected().startsWith("en");
		Identifier mark = Plaque.tex(english ? "wordmark_en" : "wordmark_zh");
		int textureW = english ? WORDMARK_EN_W : WORDMARK_ZH_W;
		int room = this.clusterX - EDGE - 16;
		float scale = Math.min(120.0F / WORDMARK_ZH_W, room / (float) textureW);
		int w = Math.round(textureW * scale);
		int h = Math.round(WORDMARK_H * scale);
		g.blit(RenderPipelines.GUI_TEXTURED, mark, EDGE, BAR + 10, 0.0F, 0.0F, w, h, textureW, WORDMARK_H, textureW, WORDMARK_H);
		int y = BAR + 14 + h;
		g.text(this.font, this.today(), EDGE + 2, y, SOFT, true);
		y += 18;
		int width = Math.min(220, room - 10);
		// with news today, fewer things to do are listed, so that both have room
		List<Component> news = Notices.today();
		y = this.list(g, Component.translatable("pause.woodland.next"), Goals.now(), y, width, news.isEmpty() ? MOST : 2);
		this.list(g, Component.translatable("pause.woodland.news"), news, y + 6, width, MOST);
	}

	/** A heading and a few things under it, as far down as there is room; where it stops. */
	private int list(final GuiGraphicsExtractor g, final Component heading, final List<Component> things, final int top, final int width, final int most) {
		int y = top;
		if (things.isEmpty() || y > this.height - 40) {
			return y;
		}
		g.fill(EDGE, y, EDGE + 3, y + 9, AMBER);
		g.text(this.font, heading, EDGE + 8, y, AMBER, true);
		y += 15;
		for (Component thing : things.subList(0, Math.min(most, things.size()))) {
			g.text(this.font, "·", EDGE + 2, y, SOFT, true);
			for (String line : Lines.of(this.font, thing, width)) {
				g.text(this.font, line, EDGE + 10, y, CREAM, true);
				y += 10;
			}
			y += 5;
			if (y > this.height - 30) {
				break;
			}
		}
		return y;
	}
}
