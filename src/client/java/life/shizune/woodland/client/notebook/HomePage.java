package life.shizune.woodland.client.notebook;

import java.util.ArrayList;
import java.util.List;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Homestead;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.Wallpapers;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.House;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The house: its plan and what is owed for it on the left, what it is made of on the right. Anything is settled at the shop. */
final class HomePage extends Page {
	/** The rooms as they lie on the ground: x, z, x, z, and the stages they belong to. */
	private static final int[][] ROOMS = {{13, -15, 19, -10, 0, 0}, {13, -17, 21, -10, 1, 9}, {14, -24, 20, -17, 2, 9}, {21, -17, 26, -11, 3, 9}, {20, -24, 26, -17, 4, 9}};
	private static final int SCALE = 5;
	private static final int CELL = 17;
	private static final int ROW = 27;
	private static final int FEW = 100;

	private int chosen = Valley.of(Minecraft.getInstance().level).count(House.SITE.wanted());
	private int over = -1;

	private static boolean atShop() {
		Minecraft mc = Minecraft.getInstance();
		return Valley.of(mc.level).has(Valley.RUNG)
			&& !mc.level.getEntitiesOfClass(GuestEntity.class, mc.player.getBoundingBox().inflate(9.0), g -> g.kind() == GuestKind.BURR).isEmpty();
	}

	private static void ask(final String what, final int many) {
		ClientPlayNetworking.send(new Ask(what, "", many));
	}

	@Override
	List<AbstractWidget> widgets(final int x, final int y) {
		Minecraft mc = Minecraft.getInstance();
		Ledger valley = Valley.of(mc.level);
		List<AbstractWidget> all = new ArrayList<>();
		if (!atShop()) {
			return all;
		}
		int code = valley.count(House.SITE.wanted());
		int owed = valley.count(Homestead.OWED);
		int pouch = Valley.of(mc.player).count(Valley.CHESTNUTS);
		if (owed > 0) {
			int few = Math.min(FEW, Math.min(owed, pouch));
			int most = Math.min(owed, pouch);
			Written some = new Written(x, y + TALL - 16, WIDE / 2 - 2, Component.translatable("screen.woodland.home.pay", few), () -> ask("pay", few));
			Written all1 = new Written(x + WIDE / 2 + 2, y + TALL - 16, WIDE / 2 - 2, Component.translatable("screen.woodland.home.pay", most), () -> ask("pay", most));
			some.active = few > 0;
			all1.active = most > few;
			all.add(some);
			all.add(all1);
		} else if (House.stage(code) < House.MOST && code == valley.count(House.SITE.built())) {
			all.add(new Written(x, y + TALL - 16, WIDE, Component.translatable("screen.woodland.home.build"), () -> ask("build", 1)));
		}
		int price = Homestead.restyling(valley, this.looks(code));
		Written restyle = new Written(x + RIGHT, y + TALL - 16, WIDE,
			price > 0 ? Component.translatable("screen.woodland.home.restyle.price", price) : Component.translatable("screen.woodland.home.restyle"), () -> ask("restyle", this.chosen));
		restyle.active = this.looks(code) != code && price <= pouch;
		all.add(restyle);
		return all;
	}

	/** A code with the looks chosen here and its own number of rooms. */
	private int looks(final int code) {
		int looks = code;
		for (int part = 0; part < House.PARTS.size(); part++) {
			looks = House.with(looks, part, House.choice(this.chosen, part));
		}
		return looks;
	}

	@Override
	int state() {
		Minecraft mc = Minecraft.getInstance();
		Ledger valley = Valley.of(mc.level);
		return valley.count(Homestead.OWED) * 31 + valley.count(House.SITE.wanted()) * 7 + valley.count(House.SITE.built()) * 3 + Valley.of(mc.player).count(Valley.CHESTNUTS) + (atShop() ? 1 : 0);
	}

	@Override
	void draw(final GuiGraphicsExtractor g, final int x, final int y, final int mouseX, final int mouseY) {
		Ledger valley = Valley.of(Minecraft.getInstance().level);
		int wanted = House.stage(valley.count(House.SITE.wanted()));
		int built = House.stage(valley.count(House.SITE.built()));
		int owed = valley.count(Homestead.OWED);
		int row = heading(g, Component.translatable("screen.woodland.home.title"), x, y) + 2;
		rooms(g, x + 6, row, built);
		row += 15 * SCALE + 8;
		if (wanted != built) {
			row = write(g, Component.translatable("screen.woodland.home.building", Component.translatable("house.woodland." + wanted)), x, row, WIDE, GREEN);
		}
		if (owed > 0) {
			write(g, Component.translatable("screen.woodland.home.owed", owed), x, row, WIDE, INK);
		} else if (wanted < House.MOST && wanted == built) {
			row = write(g, Component.translatable("screen.woodland.home.next", Component.translatable("house.woodland." + (wanted + 1)), House.price(wanted)), x, row, WIDE, INK);
			write(g, Component.translatable("house.woodland." + (wanted + 1) + ".desc"), x, row + 1, WIDE, SOFT);
		} else if (wanted == House.MOST) {
			write(g, Component.translatable("screen.woodland.home.done"), x, row, WIDE, INK);
		}
		this.looks(g, x + RIGHT, y, mouseX, mouseY);
		if (!atShop()) {
			write(g, Component.translatable("screen.woodland.home.ask"), x + RIGHT, y + TALL - 22, WIDE, SOFT);
		}
	}

	/** The rooms that stand are inked in; the next one is only sketched. */
	private static void rooms(final GuiGraphicsExtractor g, final int x, final int y, final int built) {
		for (int[] room : ROOMS) {
			boolean there = built >= room[4] && built <= room[5];
			if (there || built + 1 == room[4]) {
				box(g, x + (room[0] - 13) * SCALE, y + (room[1] + 24) * SCALE, (room[2] - room[0]) * SCALE + 2, (room[3] - room[1]) * SCALE + 2, there);
			}
		}
		// the door, then the two floors that lie over and under the rest
		g.fill(x + 4 * SCALE - 2, y + 14 * SCALE, x + 5 * SCALE, y + 14 * SCALE + 2, 0xFFE0CB98);
		for (int floor = 5; floor <= 6; floor++) {
			if (built + 1 >= floor) {
				int top = y + (floor - 5) * 38;
				box(g, x + 82, top, 40, 28, built >= floor);
				Component name = Component.translatable("house.woodland." + floor);
				g.text(font(), name, x + 102 - font().width(name) / 2, top + 10, built >= floor ? INK : FAINT, false);
			}
		}
	}

	private static void box(final GuiGraphicsExtractor g, final int x, final int y, final int w, final int h, final boolean there) {
		if (there) {
			g.fill(x, y, x + w, y + h, 0x30A0703C);
			g.outline(x, y, w, h, SOFT);
			g.outline(x + 1, y + 1, w - 2, h - 2, SOFT);
			return;
		}
		for (int i = 0; i < w; i += 4) {
			g.fill(x + i, y, x + Math.min(i + 2, w), y + 1, FAINT);
			g.fill(x + i, y + h - 1, x + Math.min(i + 2, w), y + h, FAINT);
		}
		for (int i = 0; i < h; i += 4) {
			g.fill(x, y + i, x + 1, y + Math.min(i + 2, h), FAINT);
			g.fill(x + w - 1, y + i, x + w, y + Math.min(i + 2, h), FAINT);
		}
	}

	private void looks(final GuiGraphicsExtractor g, final int x, final int y, final int mouseX, final int mouseY) {
		heading(g, Component.translatable("screen.woodland.home.looks"), x, y);
		this.over = -1;
		for (int part = 0; part < House.PARTS.size(); part++) {
			int row = y + 13 + part * ROW;
			int many = House.choices(part);
			int cell = many > 8 ? CELL - 2 : CELL;
			g.text(font(), Component.translatable("screen.woodland.home." + House.PARTS.get(part)), x, row + 1, SOFT, false);
			for (int i = 0; i < many; i++) {
				int cx = x + i * cell;
				int cy = row + 10;
				boolean lit = mouseX >= cx && mouseX < cx + cell && mouseY >= cy && mouseY < cy + CELL;
				if (lit) {
					this.over = House.with(this.chosen, part, i);
				}
				if (House.choice(this.chosen, part) == i) {
					g.fill(cx, cy, cx + cell, cy + CELL, 0x6097431F);
					g.outline(cx, cy, cell, CELL, RUST);
				} else if (lit) {
					g.fill(cx, cy, cx + cell, cy + CELL, 0x306E4A30);
				}
				if (many == 8) {
					g.item(new ItemStack(House.shown(part, i)), cx, cy);
				} else if (i == 0) {
					g.fill(cx + 4, cy + 8, cx + cell - 4, cy + 9, SOFT);
				} else {
					g.blit(RenderPipelines.GUI_TEXTURED, Woodland.id("textures/block/wallpaper_" + Wallpapers.ALL.get(i - 1) + ".png"), cx + 2, cy + 3, 0.0F, 0.0F, 11, 11, 16, 16, 16, 16);
				}
			}
		}
	}

	@Override
	boolean click() {
		if (this.over < 0 || !atShop()) {
			return false;
		}
		this.chosen = this.over;
		return true;
	}
}
