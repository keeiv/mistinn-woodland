package life.shizune.woodland.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import life.shizune.woodland.client.screen.Lines;
import life.shizune.woodland.client.screen.Panel;
import life.shizune.woodland.time.Almanac;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The day's news, on small cards at the top right of the screen: somebody passing through has stopped by the fire, the
 * wind has got up, the contest is on. They come in one under another, stay long enough to be read, and go; never more
 * than three at once, and the chat is left for people. What came today can be read again on the pause screen.
 */
public final class Notices {
	private static final int MOST = 3;
	private static final int WIDE = 190;
	/** Seconds a card stays: a few, and longer for more words. */
	private static final float STAY = 5.0F;
	private static final float A_LETTER = 0.045F;
	private static final float FADE = 0.6F;

	private record Card(Component words, float seconds, long since) {
	}

	private static final Deque<Card> WAITING = new ArrayDeque<>();
	private static final List<Card> SHOWN = new ArrayList<>();
	/** What came today, newest first, for the pause screen to remember; and which day that is. */
	private static final Deque<Component> TODAY = new ArrayDeque<>();
	private static int day = -1;
	private static final int KEPT = 6;

	private Notices() {
	}

	/** A piece of news to show. */
	public static void add(final Component words) {
		WAITING.add(new Card(words, STAY + words.getString().length() * A_LETTER, 0L));
		Minecraft mc = Minecraft.getInstance();
		int now = mc.level == null ? -1 : Almanac.day(mc.level);
		if (now != day) {
			TODAY.clear();
			day = now;
		}
		TODAY.addFirst(words);
		while (TODAY.size() > KEPT) {
			TODAY.removeLast();
		}
	}

	/** Today's news, newest first; none once the day has turned. */
	public static List<Component> today() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || Almanac.day(mc.level) != day) {
			return List.of();
		}
		return List.copyOf(TODAY);
	}

	/** The news being shown now and waiting, for tests. */
	public static List<Component> all() {
		List<Component> all = new ArrayList<>();
		SHOWN.forEach(c -> all.add(c.words));
		WAITING.forEach(c -> all.add(c.words));
		return all;
	}

	public static void clear() {
		WAITING.clear();
		SHOWN.clear();
		TODAY.clear();
		day = -1;
	}

	static void draw(final GuiGraphicsExtractor g, final Font font) {
		long now = System.nanoTime();
		SHOWN.removeIf(c -> (now - c.since) / 1.0E9F > c.seconds);
		while (SHOWN.size() < MOST && !WAITING.isEmpty()) {
			Card next = WAITING.poll();
			SHOWN.add(new Card(next.words, next.seconds, now));
		}
		int wide = Math.min(WIDE, g.guiWidth() / 3);
		int y = 6;
		for (Card card : SHOWN) {
			float t = (now - card.since) / 1.0E9F;
			float shown = Math.min(Mth.clamp(t / FADE, 0.0F, 1.0F), Mth.clamp((card.seconds - t) / FADE, 0.0F, 1.0F));
			// it slides in from the right as it comes
			int slide = Math.round((1.0F - Mth.clamp(t / FADE, 0.0F, 1.0F)) * 24.0F);
			List<String> rows = Lines.of(font, card.words, wide - 16);
			int tall = rows.size() * 10 + 8;
			int x = g.guiWidth() - wide - 6 + slide;
			int alpha = Math.max(8, (int) (255 * shown));
			g.fill(x, y, x + wide, y + tall, (int) (0x90 * shown) << 24 | 0x081414);
			g.fill(x, y, x + 2, y + tall, alpha << 24 | Panel.AMBER & 0xFFFFFF);
			int row = y + 5;
			for (String line : rows) {
				g.text(font, line, x + 8, row, alpha << 24 | Panel.TEXT & 0xFFFFFF, false);
				row += 10;
			}
			y += tall + 4;
		}
	}
}
