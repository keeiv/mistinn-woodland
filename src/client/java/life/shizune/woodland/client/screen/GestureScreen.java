package life.shizune.woodland.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.WoodlandClient;
import life.shizune.woodland.guest.Gesture;
import life.shizune.woodland.net.Ask;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Ten gestures to pick from; the keys one to nought do the same. */
public final class GestureScreen extends Screen {
	private static final int ACROSS = 5;
	private static final int BOX = 46;
	private static final int W = ACROSS * BOX + 20;
	private static final int H = 2 * BOX + 34;

	public GestureScreen() {
		super(Component.translatable("screen.woodland.gestures"));
	}

	private int at(final double x, final double y) {
		int across = Mth.floor((x - (this.width - W) / 2.0 - 10.0) / BOX);
		int down = Mth.floor((y - this.top() - 24.0) / BOX);
		return across < 0 || across >= ACROSS || down < 0 || down > 1 ? -1 : down * ACROSS + across;
	}

	private int top() {
		return this.height - H - 34;
	}

	private void make(final int which) {
		ClientPlayNetworking.send(new Ask("gesture", Gesture.values()[which].id(), 1));
		this.onClose();
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		int which = this.at(event.x(), event.y());
		if (which >= 0) {
			this.make(which);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		int which = event.key() == InputConstants.KEY_0 ? 9 : event.key() - InputConstants.KEY_1;
		if (which >= 0 && which < Gesture.values().length) {
			this.make(which);
			return true;
		}
		if (WoodlandClient.GESTURES.matches(event)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		int x = (this.width - W) / 2;
		int y = this.top();
		Panel.draw(g, x, y, W, H);
		g.text(this.font, this.title, x + 12, y + 10, Panel.AMBER, false);
		int lit = this.at(mouseX, mouseY);
		for (Gesture gesture : Gesture.values()) {
			int i = gesture.ordinal();
			int bx = x + 10 + i % ACROSS * BOX;
			int by = y + 24 + i / ACROSS * BOX;
			g.fill(bx + 1, by + 1, bx + BOX - 1, by + BOX - 1, i == lit ? 0x603F6B5E : 0x18FFFFFF);
			g.blit(RenderPipelines.GUI_TEXTURED, Woodland.id("textures/gui/gesture/" + gesture.id() + ".png"), bx + 11, by + 5, 0.0F, 0.0F, 24, 24, 24, 24);
			Component name = Component.translatable("gesture.woodland." + gesture.id());
			g.text(this.font, name, bx + (BOX - this.font.width(name)) / 2, by + 33, i == lit ? Panel.AMBER : Panel.TEXT, false);
			g.text(this.font, String.valueOf((i + 1) % 10), bx + 4, by + 4, Panel.DIM, false);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
