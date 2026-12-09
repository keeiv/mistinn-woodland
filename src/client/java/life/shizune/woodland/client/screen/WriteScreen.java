package life.shizune.woodland.client.screen;

import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.OwnLetter;
import life.shizune.woodland.net.Ask;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** A sheet of paper at the letterbox, to oneself, and when it should come. What was begun stays until it is posted. */
public final class WriteScreen extends Screen {
	private static final int W = 300;
	private static final int H = 190;
	private static final Identifier STAMP = Woodland.id("textures/item/self_letter.png");

	private static final int PAPER = 0xFFEDE3C8;
	private static final int INK = 0xFF3A2C22;
	private static final int FAINT = 0x9A8B70;

	private static String begun = "";
	private static int when = 1;

	public WriteScreen() {
		super(Component.translatable("screen.woodland.write"));
	}

	@Override
	protected void init() {
		int x = (this.width - W) / 2;
		int y = (this.height - H) / 2;
		MultiLineEditBox paper = MultiLineEditBox.builder().setX(x + 12).setY(y + 36).setPlaceholder(Component.translatable("screen.woodland.write.hint").withColor(FAINT))
			.setTextColor(INK).setCursorColor(INK).setTextShadow(false).setShowBackground(false)
			.build(this.font, W - 24, 92, this.title);
		paper.setCharacterLimit(OwnLetter.LONG);
		paper.setValue(begun);
		paper.setValueListener(words -> begun = words);
		this.addRenderableWidget(paper);
		this.setInitialFocus(paper);
		this.addRenderableWidget(new Panel.Row(x + 12, y + H - 52, W - 24, ItemStack.EMPTY, Component.translatable("screen.woodland.write.when"),
			Component.translatable("screen.woodland.write." + OwnLetter.WHEN.get(when)), () -> {
				when = (when + 1) % OwnLetter.WHEN.size();
				this.rebuildWidgets();
			}));
		this.addRenderableWidget(new Panel.Row(x + 12, y + H - 30, W - 24, ItemStack.EMPTY, Component.translatable("screen.woodland.write.post"), Component.empty(), () -> {
			if (!begun.isBlank()) {
				ClientPlayNetworking.send(new Ask("post", begun, when + 1));
				begun = "";
				this.onClose();
			}
		}));
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		int x = (this.width - W) / 2;
		int y = (this.height - H) / 2;
		Panel.draw(g, x, y, W, H);
		g.fill(x + 12, y + 36, x + W - 12, y + 128, PAPER);
		g.blit(RenderPipelines.GUI_TEXTURED, STAMP, x + 11, y + 9, 0.0F, 0.0F, 16, 16, 16, 16);
		g.text(this.font, this.title, x + 32, y + 8, Panel.AMBER, false);
		g.text(this.font, Component.translatable("screen.woodland.write.under"), x + 32, y + 20, Panel.SOFT, false);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
