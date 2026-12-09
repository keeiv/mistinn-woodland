package life.shizune.woodland.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The lighthouse out at sea, behind whoever first came up the path, was dark when they came. Once word has come from
 * the inn by the sea that the valley's bell was heard over there, it is lit again on most clear nights: one slow light
 * low on the water to the south, coming and going. Like the sky, it keeps its distance; nobody reaches it from here.
 */
public final class FarLight {
	/** The letter that brings word from the inn. */
	public static final String WORD = "letter/nightpost_inn";
	private static final RenderType LIGHT = RenderTypes.debugQuads();
	/**
	 * Out to sea, south-west, where the valley's rim is lowest. It is drawn near and small, so that only what stands
	 * close can hide it, as a far light over the treetops is hidden only by what is near.
	 */
	private static final Vec3 WAY = new Vec3(-0.5, 0.0, 1.0).normalize();
	private static final double FAR = 16.0;
	private static final double RISE = 0.105;
	/** One turn of the lamp, and how long it is seen of each. */
	private static final int TURN = 200;
	private static final double FLASH = 0.16;
	private static final int WARM = 0xFFD890;
	private static final int SEGMENTS = 10;

	private FarLight() {
	}

	/** Whether it is lit for whoever is looking now. */
	public static boolean lit(final Minecraft mc) {
		if (mc.level == null || mc.player == null || mc.level.dimension() != Level.OVERWORLD || mc.level.isRaining()) {
			return false;
		}
		double hour = Almanac.hour(mc.level);
		return Valley.of(mc.player).count(WORD) > 0 && (hour >= 20.0 || hour < 5.0)
			// the forest's day turns at six in the morning, so the small hours still belong to the night before
			&& tonight(Almanac.day(mc.level));
	}

	/** Most nights, not all: on the others it is dark, as it used to be. */
	public static boolean tonight(final int night) {
		return RandomSource.create(night * 4517L + 7L).nextInt(3) != 0;
	}

	/** How bright it is at this moment, between the steady ember and the full sweep of the lamp past. */
	public static float bright(final double time) {
		double at = (time % TURN) / TURN;
		double flash = at < FLASH ? Math.sin(Math.PI * at / FLASH) : 0.0;
		return (float) (0.18 + 0.82 * flash * flash);
	}

	static void submit(final LevelRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		if (!lit(mc)) {
			return;
		}
		double time = mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float bright = bright(time);
		// just over the far rim, whatever height one looks from: a light out past the fog, never nearer
		Vec3 middle = WAY.scale(FAR).add(0.0, FAR * RISE, 0.0);
		context.submitNodeCollector().submitCustomGeometry(context.poseStack(), LIGHT, (pose, buffer) -> {
			glow(pose, buffer, middle, 0.6 + 0.7 * bright, 0.3F * bright);
			glow(pose, buffer, middle, 0.1, 0.5F + 0.5F * bright);
		});
	}

	/** A round glow facing whoever looks, brightest in the middle and gone at its edge. */
	private static void glow(final PoseStack.Pose pose, final VertexConsumer buffer, final Vec3 middle, final double size, final float alpha) {
		Vec3 across = new Vec3(middle.z, 0.0, -middle.x).normalize();
		Vec3 up = across.cross(middle.normalize()).normalize();
		int centre = colour(alpha);
		int edge = colour(0.0F);
		for (int i = 0; i < SEGMENTS; i++) {
			double a = Math.PI * 2.0 * i / SEGMENTS;
			double b = Math.PI * 2.0 * (i + 1) / SEGMENTS;
			Vec3 one = middle.add(across.scale(Math.cos(a) * size)).add(up.scale(Math.sin(a) * size));
			Vec3 two = middle.add(across.scale(Math.cos(b) * size)).add(up.scale(Math.sin(b) * size));
			// both ways round, so that whichever side faces the eye is drawn
			vertex(pose, buffer, middle, centre);
			vertex(pose, buffer, middle, centre);
			vertex(pose, buffer, one, edge);
			vertex(pose, buffer, two, edge);
			vertex(pose, buffer, middle, centre);
			vertex(pose, buffer, two, edge);
			vertex(pose, buffer, one, edge);
			vertex(pose, buffer, middle, centre);
		}
	}

	private static void vertex(final PoseStack.Pose pose, final VertexConsumer buffer, final Vec3 at, final int colour) {
		buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(colour);
	}

	private static int colour(final float alpha) {
		return Math.clamp((int) (alpha * 255.0F), 0, 255) << 24 | WARM;
	}
}
