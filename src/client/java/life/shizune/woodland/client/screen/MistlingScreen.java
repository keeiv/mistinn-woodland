package life.shizune.woodland.client.screen;

import life.shizune.woodland.guest.Mistlings;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A name for the mistling, and whether it comes along. */
public final class MistlingScreen extends Screen {
	private static final int WIDE = 220;
	private static final int TALL = 104;

	private EditBox name;

	public MistlingScreen() {
		super(Component.translatable("screen.woodland.mistling"));
	}

	private Ledger person() {
		return Valley.of(this.minecraft.player);
	}

	@Override
	protected void init() {
		int x = (this.width - WIDE) / 2;
		int y = (this.height - TALL) / 2;
		String written = this.name == null ? Mistlings.name(this.person()) : this.name.getValue();
		this.name = new EditBox(this.font, x + 12, y + 28, WIDE - 24, 18, Component.translatable("screen.woodland.mistling.name"));
		this.name.setMaxLength(16);
		this.name.setValue(written);
		this.name.setHint(Component.translatable("screen.woodland.mistling.hint"));
		this.addRenderableWidget(this.name);
		this.setInitialFocus(this.name);
		this.addRenderableWidget(new Panel.Row(x + 12, y + 54, WIDE - 24, ItemStack.EMPTY, Component.translatable("screen.woodland.mistling.call"), Component.empty(), this::call));
		this.addRenderableWidget(new Panel.Row(x + 12, y + 74, WIDE - 24, ItemStack.EMPTY,
			Component.translatable(this.person().has(Mistlings.STAYS) ? "screen.woodland.mistling.come" : "screen.woodland.mistling.stay"), Component.empty(), () -> {
				ClientPlayNetworking.send(new Ask("miststay", "", 1));
				this.onClose();
			}));
	}

	private void call() {
		if (!this.name.getValue().isBlank()) {
			ClientPlayNetworking.send(new Ask("mistname", this.name.getValue(), 1));
			this.onClose();
		}
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (event.isConfirmation() && this.getFocused() == this.name) {
			this.call();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		Panel.draw(g, (this.width - WIDE) / 2, (this.height - TALL) / 2, WIDE, TALL);
		g.text(this.font, this.title, (this.width - this.font.width(this.title)) / 2, (this.height - TALL) / 2 + 11, Panel.AMBER, false);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
