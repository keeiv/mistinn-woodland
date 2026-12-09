package life.shizune.woodland.client;

import java.util.List;
import life.shizune.woodland.client.screen.Lines;
import life.shizune.woodland.client.screen.Panel;
import life.shizune.woodland.item.SpeciesItem;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Places;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The first day, spelled out: a small card under the corner saying the one thing to do next, in plain words with the key
 * to press, and where it is to be done, which way and how far. It goes once the notebook has been opened, which says the
 * rest.
 */
public final class FirstSteps {
	private static final int WIDTH = 150;
	/** Under the corner once it shows, at the very top before. */
	private static final int TOP = 50;
	/** The arrows for the eight ways round, the first straight ahead. */
	private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

	/** One step: what it says, and where it is done, if anywhere. */
	public record Step(String id, @Nullable BlockPos where, @Nullable String place) {
	}

	private FirstSteps() {
	}

	/** The step somebody is on, or none once they have found the notebook. */
	public static @Nullable Step now(final Ledger valley, final Ledger person, final Player player) {
		boolean story = !valley.has(Valley.FREE);
		if (story && !valley.has(Valley.HUNG)) {
			return new Step("hang", Places.BELL, "bell");
		}
		if (story && !valley.has(Valley.RUNG)) {
			return new Step("ring", Places.BELL, "bell");
		}
		if (story && valley.many("name/") == 0) {
			return carrying(player) ? new Step("desk", Places.DESK, "desk") : new Step("find", null, null);
		}
		if (!person.has(Valley.READ_BOOK)) {
			return new Step("book", null, null);
		}
		return null;
	}

	/** Whether there is something in the pouch whose word is still missing. */
	private static boolean carrying(final Player player) {
		for (ItemStack stack : player.getInventory()) {
			if (stack.getItem() instanceof SpeciesItem item && !Valley.known(item.species().id())) {
				return true;
			}
		}
		return false;
	}

	static void draw(final GuiGraphicsExtractor g, final Font font, final Minecraft mc) {
		Step step = now(Valley.of(mc.level), Valley.of(mc.player), mc.player);
		if (step == null) {
			return;
		}
		int top = Valley.of(mc.level).has(Valley.RUNG) ? TOP : 6;
		Component what = Component.translatable("first.woodland." + step.id(), WoodlandClient.NOTEBOOK.getTranslatedKeyMessage());
		Component there = null;
		String arrow = "";
		if (step.where() != null) {
			double dx = step.where().getX() + 0.5 - mc.player.getX();
			double dz = step.where().getZ() + 0.5 - mc.player.getZ();
			int far = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
			there = far <= 3 ? Component.translatable("first.woodland.here." + step.place()) : Component.translatable("first.woodland.there." + step.place(), far);
			arrow = far <= 3 ? "◆" : ARROWS[way(dx, dz, mc.player.getYRot())];
		}
		// as wide as the way there needs, so the distance never runs off the card
		int width = there == null ? WIDTH : Math.max(WIDTH, font.width(there) + 26);
		List<String> lines = Lines.of(font, what, width - 14);
		int h = 18 + lines.size() * 10 + (there == null ? 4 : 16);
		g.fill(6, top, 6 + width, top + h, 0x90081414);
		g.fill(6, top, 8, top + h, Panel.AMBER);
		g.text(font, Component.translatable("first.woodland.title"), 13, top + 5, Panel.AMBER, false);
		int y = top + 17;
		for (String line : lines) {
			g.text(font, line, 13, y, Panel.TEXT, false);
			y += 10;
		}
		if (there != null) {
			g.text(font, arrow, 13, y + 3, Panel.AMBER, false);
			g.text(font, there, 25, y + 3, Panel.SOFT, false);
		}
	}

	/** Which of the eight arrows points at something this far off, for somebody looking this way. */
	public static int way(final double dx, final double dz, final float yaw) {
		float toward = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
		float turn = Mth.wrapDegrees(toward - yaw);
		return Math.floorMod(Math.round(turn / 45.0F), 8);
	}
}
