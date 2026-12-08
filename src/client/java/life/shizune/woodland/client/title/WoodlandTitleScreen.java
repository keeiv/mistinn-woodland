package life.shizune.woodland.client.title;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.screen.Lines;
import life.shizune.woodland.guest.GuestKind;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommonButtons;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/**
 * The title screen of 霧宿：森語. Somebody from the valley is standing in the clearing by the bell ({@link Greeter}) and has
 * something to say. On the right hang wooden plaques, turned into the screen and swaying a little ({@link Plaque}). Along
 * the top, where this is, what time of day it is where the player sits, and the version. Everything follows the pointer
 * by a different distance, so the clearing has depth.
 *
 * <p>It is a {@link TitleScreen} (other mods and the game test look for one) that keeps none of the vanilla parts but the
 * version line.
 */
public final class WoodlandTitleScreen extends TitleScreen {
	private static final int WORDMARK_H = 120;
	private static final int WORDMARK_ZH_W = 516;
	private static final int WORDMARK_EN_W = 696;
	/** Where the bell stands in the wordmark, for the middle of the ring. */
	private static final int BELL_U = 12;
	private static final int BELL_V = 6;
	private static final int BELL_SIZE = 114;
	private static final int BAR = 22;
	private static final int EDGE = 12;
	private static final int GAP = 8;
	/** The least height of the strip the guest's words stand in. */
	private static final int VOICE_H = 46;
	/** How far the plaques lean into the screen, their right side higher, and how much the pointer adds. */
	private static final float LEAN = -0.10F;
	private static final float LEAN_POINTER = 0.03F;
	private static final float FADE_SECONDS = 1.6F;
	private static final int VERDIGRIS = 0xFF7FBFA0;
	private static final int AMBER = 0xFFF4D58C;
	private static final int CREAM = 0xFFEDE6D0;
	private static final int SOFT = 0xFFA9C4B4;
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm");

	private final long opened = System.nanoTime();
	private final List<Plaque> plaques = new ArrayList<>();
	private GuestKind guest = Greeter.today();
	private Component hello = Greeter.hello(this.guest);
	/** The plaques' turn into the screen, and its inverse, as last drawn. */
	private final Matrix3x2f cluster = new Matrix3x2f();
	private final Matrix3x2f inverse = new Matrix3x2f();
	private int clusterX;
	private int clusterY;
	private int clusterW;
	/** Where the words under the wordmark end, as last drawn; nobody's hat goes above it. */
	private int nameEnd = 84;
	private int mouseX;
	private int mouseY;
	/** The pointer's offset from the middle, -0.5 to 0.5, eased so the clearing follows it softly. */
	private float lookX;
	private float lookY;
	private long last = System.nanoTime();

	public WoodlandTitleScreen() {
		super(false, new NoLogo());
	}

	/** The vanilla logo is replaced by the wordmark. */
	private static final class NoLogo extends LogoRenderer {
		NoLogo() {
			super(true);
		}

		@Override
		public void extractRenderState(final GuiGraphicsExtractor graphics, final int width, final float alpha) {
		}
	}

	/** Whether a screen is the plain title screen this one takes the place of. */
	public static boolean replaces(final Screen screen) {
		return screen.getClass() == TitleScreen.class;
	}

	/** The plaques (for tests). */
	public List<Plaque> plaques() {
		return List.copyOf(this.plaques);
	}

	/** Where the middle of a plaque is seen on the screen, as last drawn (for tests). */
	public Vector2f seen(final Plaque plaque) {
		return this.cluster.transformPosition(plaque.getX() + plaque.getWidth() / 2.0F, plaque.getY() + plaque.getHeight() / 2.0F, new Vector2f());
	}

	/** Stands a guest in the clearing (for tests). */
	public void greet(final GuestKind kind) {
		this.guest = kind;
		this.hello = Greeter.hello(kind);
	}

	private Vector2f toLocal(final double x, final double y) {
		return this.inverse.transformPosition((float) x, (float) y, new Vector2f());
	}

	private float seconds() {
		return (System.nanoTime() - this.opened) / 1.0E9F;
	}

	@Override
	protected void init() {
		GuestKind asked = Greeter.asked();
		if (asked != null && asked != this.guest) {
			this.greet(asked);
		}
		this.plaques.clear();
		int w = Mth.clamp(this.width * 47 / 100, 210, 340);
		this.clusterW = w;
		int slack = Mth.ceil((-LEAN + LEAN_POINTER) * w * 0.5F) + 4;
		this.clusterX = this.width - w - EDGE - 6;
		this.clusterY = BAR + 8 + slack;
		int room = this.height - 22 - slack - this.clusterY;
		int first = Mth.clamp(Math.round(room * 0.38F), 44, 112);
		int row = Mth.clamp((room - first - 2 * GAP) / 2, 26, 76);
		int big = Math.round(w * 0.57F);
		this.hang(0, 0, big, first, new Plaque.Words("menu.woodland.valley", "valley", Plaque.Kind.LARGE), () -> new SelectWorldScreen(this));
		this.hang(big + GAP, 0, w - big - GAP, first, new Plaque.Words("menu.woodland.new", null, Plaque.Kind.PAINTED), () -> new ModeSelectScreen(this));
		int y = first + GAP;
		int half = (w - GAP) / 2;
		this.hang(0, y, half, row, new Plaque.Words("menu.woodland.friends", "friends", Plaque.Kind.PLAIN),
			() -> this.minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this)).active = this.minecraft.allowsMultiplayer();
		this.hang(half + GAP, y, w - half - GAP, row, new Plaque.Words("menu.woodland.book", "book", Plaque.Kind.PLAIN), () -> new GuestBookScreen(this, this.guest));
		y += row + GAP;
		boolean mods = FabricLoader.getInstance().isModLoaded("modmenu");
		// three boards as wide as their words ask, the rest shared out between them
		int spare = (w - 2 * GAP - this.need("options") - this.need("mods") - this.need("quit")) / 3;
		int options = mods ? this.need("options") + spare : Math.round(w * 0.55F);
		this.hang(0, y, options, row, new Plaque.Words("menu.woodland.options", "options", Plaque.Kind.MOSS), () -> new OptionsScreen(this, this.minecraft.options));
		int x = options + GAP;
		if (mods) {
			int basket = this.need("mods") + spare;
			this.hang(x, y, basket, row, new Plaque.Words("menu.woodland.mods", "mods", Plaque.Kind.PLAIN), this::modList);
			x += basket + GAP;
		}
		this.plaque(new Plaque(x, y, w - x, row, new Plaque.Words("menu.woodland.quit", "quit", Plaque.Kind.PLAIN), this::toLocal, this.minecraft::stop));
		this.addRenderableWidget(CommonButtons.language(20,
			b -> this.minecraft.gui.setScreen(new LanguageSelectScreen(this, this.minecraft.options, this.minecraft.getLanguageManager())), true)).setPosition(EDGE, 1);
		this.addRenderableWidget(CommonButtons.accessibility(20, b -> this.minecraft.gui.setScreen(new AccessibilityOptionsScreen(this, this.minecraft.options)), true))
			.setPosition(EDGE + 24, 1);
		Component credits = Component.translatable("title.credits");
		int creditsW = this.font.width(credits);
		this.addRenderableWidget(new PlainTextButton(this.width - creditsW - 4, this.height - 10, creditsW, 10, credits,
			b -> this.minecraft.gui.setScreen(new CreditsAndAttributionScreen(this)), this.font));
		this.lean();
	}

	/** The least width a plaque's words need. */
	private int need(final String plaque) {
		String key = "menu.woodland." + plaque;
		return 14 + Math.max(this.font.width(Component.translatable(key)), this.font.width(Component.translatable(key + ".sub")));
	}

	/** Hangs a plaque that opens a screen. */
	private Plaque hang(final int x, final int y, final int w, final int h, final Plaque.Words words, final Supplier<Screen> opens) {
		return this.plaque(new Plaque(x, y, w, h, words, this::toLocal, () -> this.minecraft.gui.setScreen(opens.get())));
	}

	/** The plaques answer to the pointer and the keys like any button; they are drawn here, inside the cluster's turn. */
	private Plaque plaque(final Plaque plaque) {
		this.plaques.add(plaque);
		return this.addWidget(plaque);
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

	/** Sets the plaques' turn for the pointer as it is now, with a little wind in it. */
	private void lean() {
		float k = LEAN + LEAN_POINTER * 2.0F * this.lookX + 0.004F * Mth.sin(this.seconds() * 0.9F);
		this.cluster.identity().translate(this.clusterX + this.lookX * 10.0F, this.clusterY + this.lookY * 8.0F - k * this.clusterW * 0.5F)
			.mul(new Matrix3x2f(1.0F, k, 0.0F, 1.0F, 0.0F, 0.0F));
		this.cluster.invert(this.inverse);
	}

	// ── Drawing ────────────────────────────────────────────────────

	@Override
	protected void extractPanorama(final GuiGraphicsExtractor g, final float a) {
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		long now = System.nanoTime();
		float ease = Math.min(1.0F, Math.min(0.1F, (now - this.last) / 1.0E9F) * 4.0F);
		this.last = now;
		this.lookX += (WoodBackdrop.look(this.mouseX, this.width) - this.lookX) * ease;
		this.lookY += (WoodBackdrop.look(this.mouseY, this.height) - this.lookY) * ease;
		float scale = Math.max(this.width / 480.0F, this.height / 270.0F);
		// the feet just behind the strip with the words, or lower for a tall one, whose hat would reach the name
		float feet = Math.max(this.height - 16 - VOICE_H + 14, this.nameEnd + 4 + Greeter.tall(this.guest) * scale);
		WoodBackdrop.draw(g, this.width, this.height, this.lookX, this.lookY,
			() -> Greeter.draw(g, this.guest, this.clusterX * 0.56F - this.lookX * 18.0F, feet - this.lookY * 9.0F, scale, this.seconds()));
		g.fillGradient(0, 0, this.width, 56, 0xB0081414, 0x00081414);
		g.fillGradient(0, this.height - 60, this.width, this.height, 0x00081414, 0xB0081414);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		this.lean();
		super.extractRenderState(g, mouseX, mouseY, a);
		g.enableScissor(0, BAR, this.width, this.height);
		g.pose().pushMatrix();
		g.pose().mul(this.cluster);
		this.cords(g);
		for (Plaque plaque : this.plaques) {
			plaque.draw(g, mouseX, mouseY);
		}
		g.pose().popMatrix();
		g.disableScissor();
		this.bar(g);
		this.name(g);
		this.voice(g);
		float dark = 1.0F - Math.min(1.0F, this.seconds() / FADE_SECONDS);
		if (dark > 0.0F) {
			g.fill(0, 0, this.width, this.height, (int) (dark * dark * 255) << 24 | 0x040C0C);
		}
	}

	/** The straw cords the plaques hang by: two from above to each of the first row, and on to the rows under it. */
	private void cords(final GuiGraphicsExtractor g) {
		for (Plaque plaque : this.plaques) {
			int from = plaque.getY() == 0 ? -this.clusterY - 40 : plaque.getY() - GAP - 2;
			for (int x : new int[] {plaque.getX() + 14, plaque.getX() + plaque.getWidth() - 22}) {
				for (int y = plaque.getY() + 3; y > from; y -= 32) {
					int part = Math.min(32, y - from);
					g.blit(RenderPipelines.GUI_TEXTURED, Plaque.tex("cord"), x, y - part, 0.0F, 64.0F - part * 2, 8, part, 16, part * 2, 16, 64);
				}
			}
		}
	}

	/** The line along the top: where this is, then the hour, the date and the version. */
	private void bar(final GuiGraphicsExtractor g) {
		g.fill(0, 0, this.width, BAR - 1, 0x90081414);
		g.fill(0, BAR - 1, this.width, BAR, 0x507FBFA0);
		LocalDateTime now = LocalDateTime.now();
		String version = FabricLoader.getInstance().getModContainer(Woodland.ID).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
		String right = now.format(CLOCK) + "   v" + version;
		int rightX = this.width - EDGE - this.font.width(right);
		g.text(this.font, right, rightX, 7, CREAM, true);
		Component hour = Component.translatable("title.woodland.hour." + hour(now.getHour()));
		int chip = rightX - 14 - this.font.width(hour);
		g.fill(chip - 5, 4, rightX - 9, 17, VERDIGRIS);
		g.fill(chip - 6, 5, rightX - 8, 16, VERDIGRIS);
		g.text(this.font, hour, chip, 7, 0xFF0C1C1C, false);
		Component place = Component.translatable("title.woodland.place");
		int x = EDGE + 58;
		g.fill(x - 8, 9, x - 5, 12, AMBER);
		g.text(this.font, place, x, 7, CREAM, true);
		Component kettle = Component.translatable("title.woodland.kettle");
		int kettleX = x + this.font.width(place) + 12;
		if (kettleX + this.font.width(kettle) < chip - 12) {
			g.text(this.font, kettle, kettleX, 7, SOFT, true);
		}
	}

	private static String hour(final int hour) {
		return hour < 5 || hour >= 20 ? "night" : hour < 9 ? "dawn" : hour < 17 ? "day" : "dusk";
	}

	/** The wordmark, and under it what the forest is said to remember. */
	private void name(final GuiGraphicsExtractor g) {
		boolean english = this.minecraft.getLanguageManager().getSelected().startsWith("en");
		Identifier mark = Plaque.tex(english ? "wordmark_en" : "wordmark_zh");
		int textureW = english ? WORDMARK_EN_W : WORDMARK_ZH_W;
		float scale = Math.min(172.0F / WORDMARK_ZH_W, (this.clusterX - EDGE - 8.0F) / textureW);
		int w = Math.round(textureW * scale);
		int h = Math.round(WORDMARK_H * scale);
		g.blit(RenderPipelines.GUI_TEXTURED, mark, EDGE, BAR + 8, 0.0F, 0.0F, w, h, textureW, WORDMARK_H, textureW, WORDMARK_H);
		int y = BAR + 12 + h;
		for (String line : Lines.of(this.font, Component.translatable("title.woodland.under"), this.clusterX - EDGE - 12)) {
			g.text(this.font, line, EDGE + 4, y, SOFT, true);
			y += 10;
		}
		this.nameEnd = y;
	}

	/** What the guest says, in a strip under its feet: the bell in a ring of eight notes, who has come, and the words. */
	private void voice(final GuiGraphicsExtractor g) {
		int x = EDGE;
		int w = Math.min(300, this.clusterX - x - 8);
		int wordsX = x + 48;
		List<String> lines = Lines.of(this.font, this.hello, w - 56);
		int h = Math.max(VOICE_H, 24 + lines.size() * 11);
		int y = this.height - 16 - h;
		g.fill(x, y, x + w, y + h, 0xD00B1817);
		g.fill(x, y, x + w, y + 1, 0x707FBFA0);
		g.fill(x, y, x + 46, y + 2, VERDIGRIS);
		this.ring(g, x + 24, y + h / 2);
		Component who = Component.translatable("title.woodland.today", Component.translatable("guest.woodland." + this.guest.id()));
		g.text(this.font, who, wordsX, y + 7, AMBER, true);
		Component trade = Component.translatable("guest.woodland." + this.guest.id() + ".trade");
		if (48 + this.font.width(who) + 8 + this.font.width(trade) < w) {
			g.text(this.font, trade, wordsX + this.font.width(who) + 8, y + 7, SOFT, true);
		}
		int lineY = y + 19;
		for (String line : lines) {
			g.text(this.font, line, wordsX, lineY, CREAM, false);
			lineY += 11;
		}
		String player = this.minecraft.getUser().getName();
		Component traveller = Component.translatable("title.woodland.traveller");
		int tab = this.font.width(player) + this.font.width(traveller) + 18;
		// the player's own tag, a tab on the strip
		g.fill(x, y - 13, x + tab, y, 0xD00B1817);
		g.text(this.font, player, x + 6, y - 10, 0xFFFFFFFF, true);
		g.text(this.font, traveller, x + 12 + this.font.width(player), y - 10, SOFT, true);
	}

	/** The bell, and the eight notes of the keeper's tune round it, lit one after another. */
	private void ring(final GuiGraphicsExtractor g, final int cx, final int cy) {
		int bell = 18;
		g.blit(RenderPipelines.GUI_TEXTURED, Plaque.tex("wordmark_zh"), cx - bell / 2, cy - bell / 2, BELL_U, BELL_V, bell, bell, BELL_SIZE, BELL_SIZE, WORDMARK_ZH_W,
			WORDMARK_H);
		float at = this.seconds() * 1.1F % 10.0F;
		for (int i = 0; i < 8; i++) {
			float angle = (i / 8.0F - 0.25F) * Mth.TWO_PI;
			int px = cx + Math.round(Mth.cos(angle) * 16.0F);
			int py = cy + Math.round(Mth.sin(angle) * 16.0F);
			float lit = Mth.clamp(1.0F - Math.abs(at - i) * 0.6F, 0.0F, 1.0F);
			g.fill(px - 1, py - 1, px + 1, py + 1, 0x907FBFA0);
			if (lit > 0.0F) {
				g.fill(px - 1, py - 1, px + 2, py + 2, (int) (255 * lit) << 24 | AMBER & 0xFFFFFF);
			}
		}
	}
}
