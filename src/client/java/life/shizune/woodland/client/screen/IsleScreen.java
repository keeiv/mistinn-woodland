package life.shizune.woodland.client.screen;

import life.shizune.woodland.Woodland;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Isle;
import life.shizune.woodland.world.Isles;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** The bell on a raft: where to, and out there what the place is to be called. */
public final class IsleScreen extends Screen {
	private static final int WIDE = 250;
	private static final int ROWS = 6;

	private final boolean out;
	private EditBox name;
	private int from;

	public IsleScreen() {
		super(Component.translatable("screen.woodland.isles"));
		this.out = Isles.here(Minecraft.getInstance().level);
	}

	private Ledger valley() {
		return Valley.of(this.minecraft.level);
	}

	private int tall() {
		return this.out ? 104 : 62 + 20 * Math.min(ROWS, this.valley().count(Isles.FOUND));
	}

	@Override
	protected void init() {
		int x = (this.width - WIDE) / 2 + 12;
		int y = (this.height - this.tall()) / 2 + 28;
		if (this.out) {
			int number = Isle.at(this.minecraft.player.getX()).number();
			String written = this.name == null ? Isles.name(this.valley(), number) : this.name.getValue();
			this.name = new EditBox(this.font, x, y, WIDE - 24, 18, Component.translatable("screen.woodland.isles.name"));
			this.name.setMaxLength(16);
			this.name.setValue(written);
			this.name.setHint(Component.translatable("isle.woodland." + new Isle(number).kind().id()));
			this.addRenderableWidget(this.name);
			this.addRenderableWidget(new Panel.Row(x, y + 24, WIDE - 24, ItemStack.EMPTY, Component.translatable("screen.woodland.isles.call"), Component.empty(), this::call));
			this.addRenderableWidget(new Panel.Row(x, y + 44, WIDE - 24, ItemStack.EMPTY, Component.translatable("screen.woodland.isles.home"), Component.empty(), () -> this.sail("home")));
			return;
		}
		int found = this.valley().count(Isles.FOUND);
		this.addRenderableWidget(new Panel.Row(x, y, WIDE - 24, new ItemStack(WoodlandItems.RAFT_TOKEN), Component.translatable(found >= Isle.MANY ? "screen.woodland.isles.all"
			: "screen.woodland.isles.new"),
			found == 0 || found >= Isle.MANY ? Component.empty() : Component.translatable("screen.woodland.isles.reeds", Isles.REEDS), () -> this.sail("new"))).active = found < Isle.MANY;
		this.from = Math.clamp(this.from, 0, Math.max(0, found - ROWS));
		for (int i = 0; i < Math.min(ROWS, found); i++) {
			// the newest first
			int number = found - 1 - this.from - i;
			Component kind = Isles.name(this.valley(), number).isEmpty() ? Component.empty() : Component.translatable("isle.woodland." + new Isle(number).kind().id());
			this.addRenderableWidget(new Panel.Row(x + 18, y + 24 + i * 20, WIDE - 42, ItemStack.EMPTY, Isles.called(this.valley(), number), kind, () -> this.sail(String.valueOf(number))));
		}
	}

	private void sail(final String where) {
		ClientPlayNetworking.send(new Ask("sail", where, 1));
		this.onClose();
	}

	private void call() {
		if (!this.name.getValue().isBlank()) {
			ClientPlayNetworking.send(new Ask("islename", this.name.getValue(), 1));
			this.onClose();
		}
	}

	@Override
	public boolean mouseScrolled(final double x, final double y, final double across, final double down) {
		if (!this.out) {
			this.from -= (int) Math.signum(down);
			this.rebuildWidgets();
		}
		return true;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (this.out && event.isConfirmation() && this.getFocused() == this.name) {
			this.call();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		int x = (this.width - WIDE) / 2;
		int y = (this.height - this.tall()) / 2;
		Panel.draw(g, x, y, WIDE, this.tall());
		g.text(this.font, this.title, (this.width - this.font.width(this.title)) / 2, y + 11, Panel.AMBER, false);
		int found = this.valley().count(Isles.FOUND);
		if (this.out) {
			return;
		}
		for (int i = 0; i < Math.min(ROWS, found); i++) {
			Identifier stamp = Woodland.id("textures/gui/isle/" + new Isle(found - 1 - this.from - i).kind().id() + ".png");
			g.fill(x + 10, y + 52 + i * 20, x + 28, y + 69 + i * 20, 0xFFE6DCC0);
			g.blit(RenderPipelines.GUI_TEXTURED, stamp, x + 11, y + 52 + i * 20, 0.0F, 0.0F, 16, 16, 16, 16);
		}
		if (found > ROWS) {
			Component more = Component.translatable("screen.woodland.isles.more", found);
			g.text(this.font, more, x + WIDE - 8 - this.font.width(more), y + 11, Panel.SOFT, false);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
