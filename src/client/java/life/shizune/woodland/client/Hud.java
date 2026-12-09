package life.shizune.woodland.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.render.ShadowLampRenderer;
import life.shizune.woodland.client.screen.Lines;
import life.shizune.woodland.client.screen.Panel;
import life.shizune.woodland.client.screen.TalkScreen;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What is written over the world: the hour, the season and the pouch in a corner, and now and then a tale told line by
 * line, a word that has come back, or the name of a part of the valley the fog has left. No hearts and no hunger.
 */
public final class Hud {
	private static final Identifier CHESTNUT = Woodland.id("textures/item/chestnut.png");
	/** How long a word or a place stays up, in seconds. */
	private static final float STAY = 4.5F;

	/** One line of a tale, or a banner. */
	private record Told(Component words, @Nullable Component under, ItemStack icon, float seconds, boolean banner) {
	}

	/** Seconds for a line that a newer tale is waiting behind. */
	private static final float HURRIED = 2.8F;
	private static final Deque<Told> TO_TELL = new ArrayDeque<>();
	private static @Nullable Told now;
	private static long since;
	/** When the fog last turned the traveller round. */
	private static long turned;

	private Hud() {
	}

	static void init() {
		for (Identifier gone : new Identifier[] {VanillaHudElements.HEALTH_BAR, VanillaHudElements.FOOD_BAR, VanillaHudElements.ARMOR_BAR, VanillaHudElements.AIR_BAR,
			VanillaHudElements.INFO_BAR, VanillaHudElements.EXPERIENCE_LEVEL, VanillaHudElements.INFO_BAR_FOREGROUND}) {
			HudElementRegistry.removeElement(gone);
		}
		HudElementRegistry.addLast(Woodland.id("almanac"), Hud::draw);
	}

	static void clear() {
		TO_TELL.clear();
		now = null;
	}

	/** Whether something is still being told. */
	static boolean telling() {
		return now != null || !TO_TELL.isEmpty();
	}

	public static void tell(final Show show) {
		// what is still waiting from an earlier tale is told faster, so that the words keep up with the hands
		List<Told> waiting = new ArrayList<>(TO_TELL);
		TO_TELL.clear();
		waiting.forEach(t -> TO_TELL.add(new Told(t.words, t.under, t.icon, Math.min(t.seconds, HURRIED), t.banner)));
		Font font = Minecraft.getInstance().font;
		for (Component line : show.lines()) {
			TO_TELL.add(new Told(line, null, ItemStack.EMPTY, 1.8F + font.width(line) * 0.0075F, false));
		}
	}

	static void word(final String species) {
		ItemStack stack = new ItemStack(WoodlandItems.SPECIES.get(species));
		// the word itself is not held up by a tale
		TO_TELL.addFirst(new Told(Component.translatable("item.woodland." + species), Component.translatable("hud.woodland.word"), stack, STAY, true));
	}

	static void reach(final String zone) {
		TO_TELL.add(new Told(Component.translatable("place.woodland." + zone), Component.translatable("hud.woodland.reach"), ItemStack.EMPTY, STAY, true));
	}

	/** The fog closes for a moment; it has something to say when it turns somebody round, and nothing when they only pass through. */
	static void turned(final boolean round) {
		turned = System.nanoTime();
		if (!round) {
			return;
		}
		TO_TELL.addFirst(new Told(Component.translatable("message.woodland.fog." + (1 + (int) (Math.random() * 4.0))), null, ItemStack.EMPTY, 3.0F, false));
	}

	private static void draw(final GuiGraphicsExtractor g, final DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			return;
		}
		float fog = 1.0F - (System.nanoTime() - turned) / 1.6E9F;
		if (fog > 0.0F) {
			g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (255 * Math.min(1.0F, fog * 1.4F)) << 24 | 0xC9D6CF);
		}
		Ledger valley = Valley.of(mc.level);
		if (valley.has(Valley.RUNG) && (mc.gui.screen() == null || mc.gui.screen() instanceof TalkScreen)) {
			corner(g, mc.font, valley, mc);
		}
		if (mc.gui.screen() == null) {
			FirstSteps.draw(g, mc.font, mc);
			Notices.draw(g, mc.font);
		}
		Component shadow = ShadowLampRenderer.read();
		if (shadow != null && mc.gui.screen() == null) {
			int half = mc.font.width(shadow) / 2;
			int y = g.guiHeight() / 2 - 25;
			g.fill(g.guiWidth() / 2 - half - 6, y - 3, g.guiWidth() / 2 + half + 6, y + 11, 0x96081414);
			g.text(mc.font, shadow, g.guiWidth() / 2 - half, y, Panel.TEXT, true);
		}
		told(g, mc.font, OverlayRoom.rows());
	}

	private static void corner(final GuiGraphicsExtractor g, final Font font, final Ledger valley, final Minecraft mc) {
		String season = Almanac.season(mc.level).name().toLowerCase(Locale.ROOT);
		Component day = valley.has(Valley.OWN_CLOCK) ? Component.translatable("season.woodland." + season)
			: Component.translatable("hud.woodland.day", Component.translatable("season.woodland." + season), Almanac.dayOfSeason(mc.level));
		String hour = Almanac.written(mc.level);
		String nuts = String.valueOf(Valley.of(mc.player).count(Valley.CHESTNUTS));
		int w = Math.max(64, font.width(day) + 14);
		g.fill(6, 6, 6 + w, 44, 0x90081414);
		g.fill(6, 6, 8, 44, seasonColour(season));
		g.text(font, day, 13, 10, Panel.SOFT, false);
		g.text(font, hour, 13, 21, Panel.TEXT, false);
		g.blit(RenderPipelines.GUI_TEXTURED, CHESTNUT, 12, 31, 0.0F, 0.0F, 11, 11, 16, 16, 16, 16);
		g.text(font, nuts, 26, 33, Panel.AMBER, false);
	}

	private static int seasonColour(final String season) {
		return switch (season) {
			case "spring" -> 0xFFE2A0AE;
			case "summer" -> 0xFF7FBF6A;
			case "autumn" -> 0xFFE09A4A;
			default -> 0xFFB8D4DE;
		};
	}

	private static void told(final GuiGraphicsExtractor g, final Font font, final int below) {
		// a talk or a page comes first; the tale waits
		if (now == null && !TO_TELL.isEmpty() && Minecraft.getInstance().gui.screen() == null) {
			now = TO_TELL.poll();
			since = System.nanoTime();
		}
		if (now == null) {
			return;
		}
		float t = (System.nanoTime() - since) / 1.0E9F;
		if (t > now.seconds) {
			now = null;
			return;
		}
		float shown = Math.min(Mth.clamp(t / 0.5F, 0.0F, 1.0F), Mth.clamp((now.seconds - t) / 0.5F, 0.0F, 1.0F));
		int alpha = Math.max(8, (int) (255 * shown)) << 24;
		int centre = g.guiWidth() / 2;
		if (now.banner) {
			banner(g, font, now, centre, alpha, shown);
			return;
		}
		List<String> lines = Lines.of(font, now.words, Math.min(340, g.guiWidth() - 40));
		// the last row stays put and the others stand on it, clear of whatever is written above the hotbar
		int y = g.guiHeight() - 78 - 14 * lines.size() - 10 * Math.max(0, below - 1);
		for (String line : lines) {
			int half = font.width(line) / 2;
			g.fill(centre - half - 8, y - 3, centre + half + 8, y + 11, (int) (150 * shown) << 24 | 0x081414);
			g.text(font, line, centre - half, y, alpha | Panel.TEXT & 0xFFFFFF, true);
			y += 14;
		}
	}

	private static void banner(final GuiGraphicsExtractor g, final Font font, final Told told, final int centre, final int alpha, final float shown) {
		int y = g.guiHeight() / 4;
		int reach = (int) (110 * shown);
		g.fillGradient(centre - 130, y - 14, centre + 130, y + 36, (int) (140 * shown) << 24 | 0x081414, (int) (60 * shown) << 24 | 0x081414);
		g.fill(centre - reach, y + 24, centre + reach, y + 25, alpha | 0x7FBFA0);
		g.pose().pushMatrix();
		g.pose().translate(centre, y);
		g.pose().scale(2.0F, 2.0F);
		g.text(font, told.words, -font.width(told.words) / 2, 0, alpha | Panel.AMBER & 0xFFFFFF, true);
		g.pose().popMatrix();
		if (told.under != null) {
			g.text(font, told.under, centre - font.width(told.under) / 2, y + 28, alpha | Panel.SOFT & 0xFFFFFF, false);
		}
		if (!told.icon.isEmpty()) {
			g.item(told.icon, centre - font.width(told.words) - 24, y);
		}
	}
}
