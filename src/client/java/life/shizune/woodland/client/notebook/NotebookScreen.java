package life.shizune.woodland.client.notebook;

import java.util.List;
import java.util.Locale;
import life.shizune.woodland.client.WoodlandClient;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;

/** The notebook: an old leather book with a tab for each thing it keeps. It opens where it was last closed. */
public final class NotebookScreen extends Screen {
	private static final int W = 320;
	private static final int H = 200;
	private static final int TAB_H = 20;

	private static Tab last = Tab.WORDS;

	/** What the book keeps. */
	public enum Tab {
		WORDS, MAP, HOME, PEOPLE, STEPS, LETTERS;

		private Page page() {
			return switch (this) {
				case WORDS -> new WordsPage();
				case MAP -> new MapPage();
				case HOME -> new HomePage();
				case PEOPLE -> new PeoplePage();
				case STEPS -> new StepsPage();
				case LETTERS -> new LettersPage();
			};
		}
	}

	private Tab tab;
	private Page page;
	private int seen;

	public NotebookScreen() {
		this(last);
	}

	public NotebookScreen(final Tab tab) {
		super(Component.translatable("screen.woodland.notebook"));
		this.tab = tab;
		this.page = tab.page();
	}

	/** The book open at a letter: its id, and for a small thing who sent it and what was in it. */
	public static NotebookScreen letter(final String id, final List<String> about) {
		LettersPage.read(id, about);
		return new NotebookScreen(Tab.LETTERS);
	}

	/** Every tab, for tests that want to see the whole book. */
	public static List<Tab> tabs() {
		return List.of(Tab.values());
	}

	/** A neighbour's card as the people page shows it, for the game test. */
	public static List<Component> card(final GuestKind kind) {
		return PeoplePage.card(kind, Valley.of(Minecraft.getInstance().player));
	}

	private int left() {
		return (this.width - W) / 2;
	}

	private int top() {
		return Math.max(TAB_H + 2, (this.height - H) / 2 + 8);
	}

	@Override
	protected void init() {
		// the first day's card stops once the book has been found
		if (this.minecraft.player != null && !Valley.of(this.minecraft.player).has(Valley.READ_BOOK)) {
			ClientPlayNetworking.send(new Ask("opened", "", 1));
		}
		int x = this.left() + 12;
		for (Tab each : Tab.values()) {
			// the open one has its name on it, the others only their picture
			Component name = Component.translatable("screen.woodland." + each.name().toLowerCase(Locale.ROOT));
			int wide = each == this.tab ? Page.font().width(name) + 36 : 36;
			this.addRenderableWidget(new TabButton(x, this.top() - TAB_H + 3, wide, each));
			x += wide;
		}
		this.page.widgets(this.left() + 17, this.top() + 13).forEach(this::addRenderableWidget);
	}

	private void turn(final Tab to) {
		this.tab = to;
		this.page = to.page();
		last = to;
		this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(WoodlandSounds.PAGE, 1.0F, 0.5F));
		this.rebuildWidgets();
	}

	@Override
	public void tick() {
		if (this.page.state() != this.seen) {
			this.seen = this.page.state();
			this.rebuildWidgets();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (WoodlandClient.NOTEBOOK.matches(event)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		if (this.page.click()) {
			this.rebuildWidgets();
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(final double x, final double y, final double sideways, final double up) {
		if (this.page.scroll((int) -Math.signum(up))) {
			this.rebuildWidgets();
			return true;
		}
		return super.mouseScrolled(x, y, sideways, up);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		int x = this.left();
		int y = this.top();
		g.fill(x + 4, y + 6, x + W + 4, y + H + 4, 0x60040C0C);
		g.blit(RenderPipelines.GUI_TEXTURED, Page.tex("spread"), x, y, 0.0F, 0.0F, W, H, W, H);
		this.page.draw(g, x + 17, y + 13, mouseX, mouseY);
	}

	/** A leather tab at the book's upper edge; the open one is paper. */
	private final class TabButton extends AbstractButton {
		private final Tab of;

		private TabButton(final int x, final int y, final int width, final Tab of) {
			super(x, y, width, TAB_H, Component.translatable("screen.woodland." + of.name().toLowerCase(Locale.ROOT)));
			this.of = of;
			this.setTooltip(Tooltip.create(this.getMessage()));
		}

		@Override
		public void onPress(final InputWithModifiers input) {
			NotebookScreen.this.turn(this.of);
		}

		@Override
		protected void extractContents(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
			boolean open = NotebookScreen.this.tab == this.of;
			float v = open ? 40.0F : this.isHoveredOrFocused() ? 20.0F : 0.0F;
			int x = this.getX();
			int y = this.getY();
			int half = this.getWidth() / 2;
			int rest = this.getWidth() - half;
			g.blit(RenderPipelines.GUI_TEXTURED, Page.tex("tabs"), x, y, 0.0F, v, half, TAB_H, 64, 60);
			g.blit(RenderPipelines.GUI_TEXTURED, Page.tex("tabs"), x + half, y, 64.0F - rest, v, rest, TAB_H, 64, 60);
			String name = "tab_" + this.of.name().toLowerCase(Locale.ROOT);
			g.blit(RenderPipelines.GUI_TEXTURED, Page.tex(open ? name : name + "_closed"), x + 10, y + 2, 0.0F, 0.0F, 16, 16, 16, 16);
			if (open) {
				g.text(Page.font(), this.getMessage(), x + 29, y + 6, Page.INK, false);
			}
		}

		@Override
		protected void updateWidgetNarration(final NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}
}
