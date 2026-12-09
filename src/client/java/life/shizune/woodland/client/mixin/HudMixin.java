package life.shizune.woodland.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import life.shizune.woodland.client.OverlayRoom;
import life.shizune.woodland.client.screen.Lines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The line above the hotbar breaks in two when it is wider than the window, and a long one stays long enough to be read. */
@Mixin(Hud.class)
public abstract class HudMixin {
	@Unique
	private static final int WOODLAND_MARGIN = 48;

	@Unique
	private static final int WOODLAND_KEPT = 60;

	@Shadow
	private int overlayMessageTime;

	@Shadow
	public abstract Font getFont();

	@WrapOperation(method = "extractOverlayMessage",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;textWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V"))
	private void woodland$lines(final GuiGraphicsExtractor g, final Font font, final Component text,
		final int x, final int y, final int width, final int colour, final Operation<Void> draw) {
		Screen open = Minecraft.getInstance().gui.screen();
		if (open != null && !(open instanceof ChatScreen)) {
			// it waits behind a screen, and is there to be read afterwards
			this.overlayMessageTime = Math.max(this.overlayMessageTime, WOODLAND_KEPT);
			return;
		}
		int room = Math.min(g.guiWidth() - WOODLAND_MARGIN, 320);
		if (width <= room) {
			OverlayRoom.take(1);
			draw.call(g, font, text, x, y, width, colour);
			return;
		}
		List<String> lines = Lines.of(font, text, room);
		OverlayRoom.take(lines.size());
		int row = y - (lines.size() - 1) * (font.lineHeight + 1);
		for (String line : lines) {
			g.text(font, line, -font.width(line) / 2, row, colour, true);
			row += font.lineHeight + 1;
		}
	}

	@Inject(method = "setOverlayMessage", at = @At("TAIL"))
	private void woodland$longer(final Component text, final boolean animate, final CallbackInfo ci) {
		this.overlayMessageTime = Math.clamp(this.getFont().width(text) / 2, this.overlayMessageTime, 160);
	}
}
