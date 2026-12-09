package life.shizune.woodland.client.notebook;

import java.util.List;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.NameDays;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;

/** Everybody who lives here, and what there is to do next. */
final class PeoplePage extends Page {
	@Override
	List<AbstractWidget> widgets(final int x, final int y) {
		Minecraft mc = Minecraft.getInstance();
		boolean trusted = mc.hasSingleplayerServer() || mc.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
		if (!trusted || !Valley.of(mc.level).has(Valley.FREE)) {
			return List.of();
		}
		Component words = Component.translatable(mc.player.isCreative() ? "screen.woodland.creative.off" : "screen.woodland.creative.on");
		return List.of(new Written(x + RIGHT, y + TALL - 16, WIDE, words, () -> {
			ClientPlayNetworking.send(new Ask("creative", "", 1));
			mc.gui.setScreen(null);
		}));
	}

	@Override
	void draw(final GuiGraphicsExtractor g, final int x, final int y, final int mouseX, final int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		Ledger valley = Valley.of(mc.level);
		Ledger person = Valley.of(mc.player);
		int row = heading(g, Component.translatable("screen.woodland.people"), x, y) + 1;
		for (GuestKind kind : GuestKind.values()) {
			boolean here = kind.here(valley);
			g.text(font(), here ? Component.translatable("guest.woodland." + kind.id()) : Component.literal("……"), x, row, here ? INK : FAINT, false);
			if (here) {
				g.text(font(), "♣".repeat(Math.min(6, person.count("friend/" + kind.id()) / 3)), x + 72, row, GREEN, false);
				if (NameDays.open(mc.level, person, kind)) {
					g.blit(RenderPipelines.GUI_TEXTURED, Woodland.id("textures/item/birthday_cake.png"), x + 113, row - 2, 0.0F, 0.0F, 12, 12, 16, 16, 16, 16);
				}
				if (valley.has("note/" + kind.id())) {
					g.text(font(), "♪", x + 128, row, RUST, false);
				}
			}
			row += 15;
		}
		int right = heading(g, Component.translatable("screen.woodland.next"), x + RIGHT, y) + 1;
		Goals.write(g, x + RIGHT, right, 6);
	}
}
