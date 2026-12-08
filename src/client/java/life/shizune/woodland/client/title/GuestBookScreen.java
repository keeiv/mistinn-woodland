package life.shizune.woodland.client.title;

import java.util.List;
import life.shizune.woodland.client.screen.Lines;
import life.shizune.woodland.client.screen.Panel;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.registry.WoodlandSounds;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The guest book on the title screen: a page for each of the eight, with what they do, what people say of them and
 * something they said at the door. Turning to a page, its guest hums. One of them can be asked to wait in the clearing.
 */
public final class GuestBookScreen extends Screen {
	private static final int LIST_W = 92;
	private static final int ROW = 18;
	private static final int PAD = 12;

	private final Screen back;
	private final long opened = System.nanoTime();
	private GuestKind open;
	private Component hello;

	public GuestBookScreen(final Screen back, final GuestKind first) {
		super(Component.translatable("book.woodland.title"));
		this.back = back;
		this.open = first;
		this.hello = Greeter.hello(first);
	}

	private int panelW() {
		return Math.min(this.width - 16, 460);
	}

	private int panelH() {
		return Math.min(this.height - 16, 236);
	}

	private int left() {
		return (this.width - this.panelW()) / 2;
	}

	private int top() {
		return (this.height - this.panelH()) / 2;
	}

	@Override
	protected void init() {
		int x = this.left() + PAD;
		int y = this.top() + 28;
		for (GuestKind kind : Greeter.all()) {
			this.addRenderableWidget(new Panel.Row(x, y, LIST_W, ItemStack.EMPTY, Component.translatable("guest.woodland." + kind.id()),
				Component.literal(kind == this.open ? "◆" : ""), () -> this.turn(kind)));
			y += ROW;
		}
		GuestKind asked = Greeter.asked();
		int foot = this.top() + this.panelH() - 26;
		int wide = this.left() + this.panelW() - PAD - this.wordsX();
		this.addRenderableWidget(new Panel.Row(x, foot, LIST_W, ItemStack.EMPTY, Component.translatable("gui.back"), Component.empty(), this::onClose));
		this.addRenderableWidget(new Panel.Row(this.wordsX(), foot - ROW, wide, ItemStack.EMPTY,
			Component.translatable(asked == this.open ? "book.woodland.staying" : "book.woodland.stay"), Component.empty(), () -> this.ask(this.open))).active = asked != this.open;
		this.addRenderableWidget(new Panel.Row(this.wordsX(), foot, wide, ItemStack.EMPTY,
			Component.translatable(asked == null ? "book.woodland.turning" : "book.woodland.turns"), Component.empty(), () -> this.ask(null))).active = asked != null;
	}

	/** Where the words begin: past the list and the picture. */
	private int wordsX() {
		return this.left() + PAD + LIST_W + 8 + this.pictureW() + 8;
	}

	private int pictureW() {
		return Math.min(150, (this.panelW() - LIST_W - 2 * PAD) * 2 / 5);
	}

	private void turn(final GuestKind kind) {
		this.open = kind;
		this.hello = Greeter.hello(kind);
		this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(WoodlandSounds.HUM, kind.pitch));
		this.rebuildWidgets();
	}

	private void ask(final @Nullable GuestKind kind) {
		Greeter.ask(kind);
		this.rebuildWidgets();
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.back);
	}

	@Override
	protected void extractPanorama(final GuiGraphicsExtractor g, final float a) {
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		WoodBackdrop.draw(g, this.width, this.height, WoodBackdrop.look(mouseX, this.width), WoodBackdrop.look(mouseY, this.height));
		g.fill(0, 0, this.width, this.height, 0x70081212);
		Panel.draw(g, this.left(), this.top(), this.panelW(), this.panelH());
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		g.text(this.font, this.title, this.left() + PAD + 2, this.top() + 12, Panel.AMBER, false);
		int x = this.left() + PAD + LIST_W + 8;
		int w = this.pictureW();
		int y = this.top() + PAD;
		int h = this.panelH() - 2 * PAD;
		// the clearing behind the guest, as a picture pasted on the page
		g.fill(x, y, x + w, y + h, 0xFF3F6B5E);
		WoodBackdrop.picture(g, x + 1, y + 1, w - 2, h - 2);
		g.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
		float scale = Math.min((w + 24.0F) / Greeter.ART_W, (h - 20.0F) / Greeter.ART_H);
		Greeter.draw(g, this.open, x + w / 2.0F, y + h - 10.0F, scale, (System.nanoTime() - this.opened) / 1.0E9F);
		g.disableScissor();
		this.page(g, this.wordsX(), y, this.left() + this.panelW() - PAD - this.wordsX());
	}

	private void page(final GuiGraphicsExtractor g, final int x, final int top, final int w) {
		String key = "guest.woodland." + this.open.id();
		g.pose().pushMatrix();
		g.pose().translate(x, top + 2);
		g.pose().scale(2.0F, 2.0F);
		g.text(this.font, Component.translatable(key), 0, 0, Panel.TEXT, true);
		g.pose().popMatrix();
		g.text(this.font, Component.translatable(key + ".trade"), x, top + 23, Panel.GREEN, false);
		g.fill(x, top + 35, x + 34, top + 36, Panel.GREEN);
		int y = top + 43;
		for (String line : Lines.of(this.font, Component.translatable(key + ".about"), w)) {
			g.text(this.font, line, x, y, Panel.SOFT, false);
			y += 11;
		}
		List<String> said = Lines.of(this.font, this.hello, w);
		// left out where a small window has no room above the buttons
		if (y + 7 + said.size() * 11 <= this.top() + this.panelH() - 26 - ROW) {
			y += 7;
			for (String line : said) {
				g.text(this.font, line, x, y, Panel.AMBER, false);
				y += 11;
			}
		}
	}
}
