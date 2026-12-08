package life.shizune.woodland.client.title;

import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The second question, after the mode: whose time the valley keeps, the forest's or the clock's on the wall. Escape goes back. */
public final class ClockSelectScreen extends Screen {
	private final Screen back;
	private final Consumer<Boolean> proceed;

	ClockSelectScreen(final Screen back, final Consumer<Boolean> proceed) {
		super(Component.translatable("clock.woodland.title"));
		this.back = back;
		this.proceed = proceed;
	}

	@Override
	protected void init() {
		int[] at = ModeSelectScreen.row(this.width, this.height);
		this.addRenderableWidget(new ChoiceCard(at[0], at[2], at[3], ModeSelectScreen.CARD_H, "clock.woodland.forest", ChoiceCard.VERDIGRIS, () -> this.pick(false)));
		this.addRenderableWidget(new ChoiceCard(at[1], at[2], at[3], ModeSelectScreen.CARD_H, "clock.woodland.own", ChoiceCard.GOLD, () -> this.pick(true)));
	}

	/** Picks a clock as a click would: true for the one on the wall. */
	public void pick(final boolean own) {
		this.proceed.accept(own);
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
		ModeSelectScreen.backdrop(g, this.width, this.height, mouseX, mouseY);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		ModeSelectScreen.words(g, this.font, this.width, this.height, this.title, Component.translatable("clock.woodland.hint"));
	}
}
