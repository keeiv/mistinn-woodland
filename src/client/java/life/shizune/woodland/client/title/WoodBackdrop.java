package life.shizune.woodland.client.title;

import java.util.List;
import life.shizune.woodland.Woodland;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

/**
 * The clearing at dusk, drawn to cover a screen: layered pixel art (480x270) with drifting mist, the bell swaying on its
 * chain, a lit window, a low fire and a few fireflies, every layer shifting a little with the pointer. Somebody can stand
 * in it, between the bell tree and the ferns nearest the one looking.
 */
public final class WoodBackdrop {
	private static final int ART_W = 480;
	private static final int ART_H = 270;
	private static final int FOG_W = 960;
	private static final int FOG_H = 120;
	private static final Identifier FAR = tex("far");
	private static final Identifier MID = tex("mid");
	private static final Identifier NEAR = tex("near");
	private static final Identifier BELL = tex("bell");
	private static final Identifier FRONT = tex("front");
	private static final Identifier FOG_FAR = tex("fog_far");
	private static final Identifier FOG_MID = tex("fog_mid");
	private static final Identifier FOG_NEAR = tex("fog_near");
	/** Where things are in the picture, in art pixels: the bell's hook, the hut's window, the fire. */
	private static final int[] HOOK = {198, 118};
	private static final int[] WINDOW = {330, 140, 6, 6};
	private static final int[] FIRE = {227, 193};
	private static final int BELL_W = 32;
	private static final int BELL_H = 40;
	private static final int FIREFLIES = 16;

	private WoodBackdrop() {
	}

	private static Identifier tex(final String name) {
		return Woodland.id("textures/gui/title/" + name + ".png");
	}

	/** How far along the screen the pointer is, from -0.5 to 0.5. */
	static float look(final int mouse, final int size) {
		return Mth.clamp(mouse / (float) Math.max(1, size) - 0.5F, -0.5F, 0.5F);
	}

	/** A part of the clearing round the fire, without the mist, filling a frame: for a painted plaque or a page. */
	static void picture(final GuiGraphicsExtractor g, final int x, final int y, final int w, final int h) {
		float scale = Math.max(w / 200.0F, h / 150.0F);
		int u = Math.round(w / scale);
		int v = Math.round(h / scale);
		for (Identifier texture : List.of(FAR, MID, NEAR)) {
			g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 250.0F - u / 2.0F, 160.0F - v / 2.0F, w, h, u, v, ART_W, ART_H);
		}
	}

	/** Draws the empty clearing over the whole screen. */
	public static void draw(final GuiGraphicsExtractor g, final int width, final int height, final float lookX, final float lookY) {
		draw(g, width, height, lookX, lookY, () -> { });
	}

	/** Draws the clearing over the whole screen, and somebody standing in it. */
	static void draw(final GuiGraphicsExtractor g, final int width, final int height, final float lookX, final float lookY, final Runnable standing) {
		float time = (System.nanoTime() / 1_000_000L % 10_000_000L) / 1000.0F;
		// room left for the nearest layer, which can shift eleven pixels sideways and six vertically
		float scale = Math.max((width + 24.0F) / ART_W, (height + 14.0F) / ART_H);
		int ox = (width - Mth.ceil(ART_W * scale)) / 2;
		int oy = (height - Mth.ceil(ART_H * scale)) / 2;
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(ox, oy);
		pose.scale(scale, scale);
		layer(g, FAR, 0.0F, lookX, lookY);
		fog(g, FOG_FAR, 70, time * 3.0F, 3.0F, lookX, lookY, 0xC0FFFFFF);
		layer(g, MID, 5.0F / scale, lookX, lookY);
		glow(g, WINDOW[0], WINDOW[1], WINDOW[2], WINDOW[3], 0.7F + 0.12F * Mth.sin(time * 1.7F), 5.0F / scale, lookX, lookY);
		float flicker = 0.6F + 0.2F * Mth.sin(time * 6.3F) + 0.15F * Mth.sin(time * 11.7F + 1.0F);
		glow(g, FIRE[0] - 3, FIRE[1] - 4, 6, 4, flicker, 5.0F / scale, lookX, lookY);
		fog(g, FOG_MID, 118, -time * 4.0F, 8.0F / scale, lookX, lookY, 0xC0FFFFFF);
		pose.pushMatrix();
		pose.translate(-lookX * 14.0F / scale, -lookY * 7.0F / scale);
		pose.pushMatrix();
		pose.translate(HOOK[0], HOOK[1]);
		pose.rotate(0.05F * Mth.sin(time * 1.1F) + 0.015F * Mth.sin(time * 2.9F));
		g.blit(RenderPipelines.GUI_TEXTURED, BELL, -BELL_W / 2, 0, 0.0F, 0.0F, BELL_W, BELL_H, BELL_W, BELL_H);
		pose.popMatrix();
		g.blit(RenderPipelines.GUI_TEXTURED, NEAR, 0, 0, 0.0F, 0.0F, ART_W, ART_H, ART_W, ART_H);
		pose.popMatrix();
		pose.popMatrix();
		standing.run();
		pose.pushMatrix();
		pose.translate(ox, oy);
		pose.scale(scale, scale);
		fireflies(g, time);
		fog(g, FOG_NEAR, 162, time * 7.0F, 20.0F / scale, lookX, lookY, 0x70FFFFFF);
		layer(g, FRONT, 22.0F / scale, lookX, lookY);
		pose.popMatrix();
	}

	/** Only the mist, drifting along the foot of the screen over whatever is behind it: for the pause menu. */
	static void mist(final GuiGraphicsExtractor g, final int width, final int height, final float strength) {
		float time = (System.nanoTime() / 1_000_000L % 10_000_000L) / 1000.0F;
		float scale = Math.max(width / (float) ART_W, height / (float) ART_H);
		int alpha = Math.round(Mth.clamp(strength, 0.0F, 1.0F) * 255.0F);
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(0.0F, height - ART_H * scale);
		pose.scale(scale, scale);
		fog(g, FOG_FAR, 120, time * 3.0F, 0.0F, 0.0F, 0.0F, alpha * 6 / 10 << 24 | 0xFFFFFF);
		fog(g, FOG_MID, 150, -time * 4.0F, 0.0F, 0.0F, 0.0F, alpha * 7 / 10 << 24 | 0xFFFFFF);
		fog(g, FOG_NEAR, 182, time * 7.0F, 0.0F, 0.0F, 0.0F, alpha * 5 / 10 << 24 | 0xFFFFFF);
		pose.popMatrix();
	}

	private static void layer(final GuiGraphicsExtractor g, final Identifier texture, final float depth, final float lookX, final float lookY) {
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(-lookX * depth, -lookY * depth * 0.5F);
		g.blit(RenderPipelines.GUI_TEXTURED, texture, 0, 0, 0.0F, 0.0F, ART_W, ART_H, ART_W, ART_H);
		pose.popMatrix();
	}

	/** A band of mist that tiles sideways, scrolled by {@code offset} art pixels. */
	private static void fog(final GuiGraphicsExtractor g, final Identifier texture, final int y, final float offset, final float depth, final float lookX,
		final float lookY, final int colour) {
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		float shift = (offset % FOG_W + FOG_W) % FOG_W;
		pose.translate(-lookX * depth - shift, y - lookY * depth * 0.5F);
		for (int i = 0; i < 2; i++) {
			g.blit(RenderPipelines.GUI_TEXTURED, texture, i * FOG_W, 0, 0.0F, 0.0F, FOG_W, FOG_H, FOG_W, FOG_H, FOG_W, FOG_H, colour);
		}
		pose.popMatrix();
	}

	private static void glow(final GuiGraphicsExtractor g, final int x, final int y, final int w, final int h, final float strength, final float depth, final float lookX,
		final float lookY) {
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(-lookX * depth, -lookY * depth * 0.5F);
		for (int ring = 3; ring >= 0; ring--) {
			g.fill(x - ring * 2, y - ring * 2, x + w + ring * 2, y + h + ring * 2, (int) (34 * strength) << 24 | 0xF4B860);
		}
		pose.popMatrix();
	}

	private static void fireflies(final GuiGraphicsExtractor g, final float time) {
		for (int i = 0; i < FIREFLIES; i++) {
			float seed = i * 12.9898F;
			float x = 40.0F + (Mth.sin(seed * 3.1F) * 0.5F + 0.5F) * 300.0F + Mth.sin(time * 0.37F + seed) * 12.0F;
			float y = 150.0F + (Mth.sin(seed * 1.7F) * 0.5F + 0.5F) * 80.0F + Mth.cos(time * 0.51F + seed) * 7.0F;
			float light = Math.max(0.0F, Mth.sin(time * 0.9F + seed * 2.0F));
			g.fill(Math.round(x), Math.round(y), Math.round(x) + 1, Math.round(y) + 1, (int) (230 * light) << 24 | 0xF8E08A);
		}
	}
}
