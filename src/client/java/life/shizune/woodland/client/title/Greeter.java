package life.shizune.woodland.client.title;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.GuestKind;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * Who stands in the clearing when the title screen opens. Any of the eight may have come, each with a few things to say;
 * or the player has asked one of them, in the guest book, to be there every time.
 */
public final class Greeter {
	/** A portrait's size in pixels, and the row its feet stand on. */
	static final int ART_W = 200;
	static final int ART_H = 215;
	private static final int FEET = 210;
	private static final int HELLOS = 3;
	private static final String ANYONE = "anyone";

	private Greeter() {
	}

	/** The eight who may come. The ninth is not a guest. */
	public static List<GuestKind> all() {
		return Stream.of(GuestKind.values()).filter(kind -> kind != GuestKind.HARMONY).toList();
	}

	/** Whoever came this time. */
	static GuestKind today() {
		GuestKind asked = asked();
		List<GuestKind> all = all();
		return asked != null ? asked : all.get(RandomSource.create().nextInt(all.size()));
	}

	/** One of the things a guest says on seeing somebody come. */
	static Component hello(final GuestKind kind) {
		return Component.translatable("guest.woodland." + kind.id() + ".hello." + (RandomSource.create().nextInt(HELLOS) + 1));
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("woodland").resolve("greeter.txt");
	}

	/** Who was asked to be there every time, or nobody. */
	public static @Nullable GuestKind asked() {
		try {
			if (Files.exists(file())) {
				String id = Files.readString(file()).trim().toLowerCase(Locale.ROOT);
				return all().stream().filter(kind -> kind.id().equals(id)).findFirst().orElse(null);
			}
		} catch (IOException error) {
			Woodland.LOGGER.warn("Could not read who was asked to wait in the clearing", error);
		}
		return null;
	}

	/** Asks one guest to be there every time, or leaves it to whoever is free. */
	public static void ask(final @Nullable GuestKind kind) {
		try {
			Files.createDirectories(file().getParent());
			Files.writeString(file(), kind == null ? ANYONE : kind.id());
		} catch (IOException error) {
			Woodland.LOGGER.warn("Could not write down who was asked to wait in the clearing", error);
		}
	}

	/** How tall a guest's portrait stands, hat and ears and all. */
	static int tall(final GuestKind kind) {
		return switch (kind) {
			case LONGREED -> 200;
			case RINGLET -> 190;
			case NIGHTPOST -> 180;
			case BURR -> 165;
			case PATTER -> 150;
			default -> 137;
		};
	}

	/** Draws a guest with its feet at a point of the screen, breathing slowly. */
	static void draw(final GuiGraphicsExtractor g, final GuestKind kind, final float x, final float feet, final float scale, final float time) {
		g.pose().pushMatrix();
		g.pose().translate(x, feet);
		g.pose().scale(scale, scale * (1.0F + 0.006F * Mth.sin(time * 1.5F)));
		g.blit(RenderPipelines.GUI_TEXTURED, Plaque.tex("guest_" + kind.id()), -ART_W / 2, -FEET, 0.0F, 0.0F, ART_W, ART_H, ART_W, ART_H);
		g.pose().popMatrix();
	}
}
