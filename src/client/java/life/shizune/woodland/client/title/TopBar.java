package life.shizune.woodland.client.title;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import life.shizune.woodland.Woodland;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * The line along the top of the valley's own screens, as on the station's in Exile: where this is and a word beside it on
 * the left; the hour of the real day, the date and the version on the right.
 */
final class TopBar {
	static final int HEIGHT = 22;
	static final int EDGE = 12;
	private static final int VERDIGRIS = 0xFF7FBFA0;
	private static final int AMBER = 0xFFF4D58C;
	private static final int CREAM = 0xFFEDE6D0;
	private static final int SOFT = 0xFFA9C4B4;
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm");

	private TopBar() {
	}

	static void draw(final GuiGraphicsExtractor g, final Font font, final int width, final Component place, final Component aside) {
		g.fill(0, 0, width, HEIGHT - 1, 0x90081414);
		g.fill(0, HEIGHT - 1, width, HEIGHT, 0x507FBFA0);
		LocalDateTime now = LocalDateTime.now();
		String version = FabricLoader.getInstance().getModContainer(Woodland.ID).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
		String right = now.format(CLOCK) + "   v" + version;
		int rightX = width - EDGE - font.width(right);
		g.text(font, right, rightX, 7, CREAM, true);
		Component hour = Component.translatable("title.woodland.hour." + hour(now.getHour()));
		int chip = rightX - 14 - font.width(hour);
		g.fill(chip - 5, 4, rightX - 9, 17, VERDIGRIS);
		g.fill(chip - 6, 5, rightX - 8, 16, VERDIGRIS);
		g.text(font, hour, chip, 7, 0xFF0C1C1C, false);
		int x = EDGE + 58;
		g.fill(x - 8, 9, x - 5, 12, AMBER);
		g.text(font, place, x, 7, CREAM, true);
		int asideX = x + font.width(place) + 12;
		if (asideX + font.width(aside) < chip - 12) {
			g.text(font, aside, asideX, 7, SOFT, true);
		}
	}

	private static String hour(final int hour) {
		return hour < 5 || hour >= 20 ? "night" : hour < 9 ? "dawn" : hour < 17 ? "day" : "dusk";
	}
}
