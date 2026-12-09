package life.shizune.woodland.client.notebook;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.screen.Lines;
import life.shizune.woodland.guest.Contest;
import life.shizune.woodland.guest.Goods;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.NameDays;
import life.shizune.woodland.guest.Questions;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.ItemStack;

/** Everybody who lives here, and what there is to do next. */
final class PeoplePage extends Page {
	/** How wide a neighbour's card is, and how good a friend one must be to know what it loves. */
	private static final int CARD = 180;
	private static final int KNOWN = 9;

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
			if (here && mouseX >= x && mouseX < x + 140 && mouseY >= row - 3 && mouseY < row + 12) {
				g.setComponentTooltipForNextFrame(font(), card(kind, person), mouseX, mouseY);
			}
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
		g.text(font(), Component.translatable("screen.woodland.people.hint"), x, row + 2, FAINT, false);
		int right = heading(g, Component.translatable("screen.woodland.next"), x + RIGHT, y) + 1;
		right = Goals.write(g, x + RIGHT, right, 3) + 2;
		season(g, x + RIGHT, right, y + TALL - 18, valley, person);
	}

	/** The days still to come this season: the gathering, the journal, and whose name day falls in it; today in rust. */
	private static void season(final GuiGraphicsExtractor g, final int x, final int y, final int bottom, final Ledger valley, final Ledger person) {
		Minecraft mc = Minecraft.getInstance();
		if (!valley.has(Valley.RUNG)) {
			return;
		}
		int today = Almanac.dayOfSeason(mc.level);
		int week = Math.floorDiv(Math.floorMod(Almanac.day(mc.level), Almanac.DAYS_IN_SEASON * 4), Almanac.DAYS_IN_SEASON);
		List<Map.Entry<Integer, Component>> days = new ArrayList<>();
		for (GuestKind kind : GuestKind.values()) {
			if (kind.here(valley) && person.count("friend/" + kind.id()) >= NameDays.KNOWN && NameDays.of(kind) / Almanac.DAYS_IN_SEASON == week) {
				days.add(Map.entry(NameDays.of(kind) % Almanac.DAYS_IN_SEASON + 1, Component.translatable("screen.woodland.season.nameday", Component.translatable("guest.woodland." + kind.id()))));
			}
		}
		Contest.Kind contest = Contest.Kind.of(Almanac.season(mc.level));
		if (contest.host.here(valley)) {
			days.add(Map.entry(Contest.DAY, Component.translatable("screen.woodland.season.contest." + contest.id())));
		}
		days.add(Map.entry(Almanac.DAYS_IN_SEASON, Component.translatable("screen.woodland.season.journal")));
		days.removeIf(day -> day.getKey() < today);
		days.sort(Map.Entry.comparingByKey());
		// the heading and at least one day, or nothing
		if (days.isEmpty() || y + 16 + font().lineHeight > bottom) {
			return;
		}
		int row = heading(g, Component.translatable("screen.woodland.season"), x, y) + 1;
		for (Map.Entry<Integer, Component> day : days) {
			if (row + font().lineHeight > bottom) {
				break;
			}
			int colour = day.getKey() == today ? RUST : SOFT;
			row = write(g, Component.translatable("screen.woodland.season.day", day.getKey(), day.getValue()), x, row, WIDE, colour) + 1;
		}
	}

	/**
	 * Who a neighbour is, as a card: its name and trade, a few words about it, what it is always saying, and what it
	 * loves most, which is only found out once one has become a good friend.
	 */
	static List<Component> card(final GuestKind kind, final Ledger person) {
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("guest.woodland." + kind.id()).withStyle(ChatFormatting.GOLD)
			.append(Component.literal("  ")).append(Component.translatable("guest.woodland." + kind.id() + ".trade").withStyle(ChatFormatting.GRAY)));
		for (String line : Lines.of(font(), Component.translatable("guest.woodland." + kind.id() + ".about"), CARD)) {
			lines.add(Component.literal(line));
		}
		lines.add(Component.translatable("screen.woodland.people.phrase", Component.translatable("guest.woodland." + kind.id() + ".phrase")).withStyle(ChatFormatting.GREEN));
		// what one has told it, when it asked
		boolean told = false;
		for (int which = 1; which <= Questions.EACH; which++) {
			String id = kind.id() + "." + which;
			int answer = person.count("q/" + id);
			if (answer > 0) {
				if (!told) {
					lines.add(Component.translatable("screen.woodland.people.told").withStyle(ChatFormatting.AQUA));
					told = true;
				}
				lines.add(Component.translatable("screen.woodland.people.told.one", Component.translatable("topic.woodland." + id),
					Component.translatable("option.woodland.q." + id + (answer == 1 ? ".a" : ".b"))).withStyle(ChatFormatting.AQUA));
			}
		}
		lines.add(person.count("friend/" + kind.id()) >= KNOWN
			? Component.translatable("screen.woodland.people.likes", new ItemStack(Goods.item("woodland:" + kind.favourite)).getHoverName()).withStyle(ChatFormatting.YELLOW)
			: Component.translatable("screen.woodland.people.likes.unknown").withStyle(ChatFormatting.GRAY));
		return lines;
	}
}
