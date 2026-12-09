package life.shizune.woodland.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.time.Sky;
import life.shizune.woodland.time.Turning;
import life.shizune.woodland.world.ValleyShape;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;

/** Draws what {@link Sky} has to show. Both keep their distance from whoever looks, so nobody ever reaches the foot of either. */
final class Heavens {
	/** The fog does not dim these: plain colour, hidden only by what stands before it. */
	private static final RenderType LIGHT = RenderTypes.debugQuads();
	/** From the outside in. */
	private static final int[] BOW = {0xE8604A, 0xF09A4A, 0xF6DC6A, 0x8ED08A, 0x6CB8DC, 0x6A86D8, 0x9A78CC};
	private static final double FAR = 64.0;
	private static final double RADIUS = 46.0;
	private static final double BAND = 0.95;
	private static final int PARTS = 56;
	private static final int FOOT = 0x7CF0C0;
	private static final int CROWN = 0x9A86F0;
	private static final double LONG = 170.0;

	private Heavens() {
	}

	static void submit(final LevelRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || Turning.now() == null) {
			return;
		}
		float bow = Sky.rainbow(mc.level);
		float curtains = Sky.curtains(mc.level);
		if (bow > 0.0F) {
			double height = ValleyShape.GROUND - 6.0 - context.levelState().cameraRenderState.pos.y;
			// it stands away from the sun
			double side = Almanac.hour(mc.level) < 12.0 ? -1.0 : 1.0;
			context.submitNodeCollector().submitCustomGeometry(context.poseStack(), LIGHT, (pose, buffer) -> bow(pose, buffer, bow, height, side));
		}
		if (curtains > 0.0F) {
			double time = mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
			context.submitNodeCollector().submitCustomGeometry(context.poseStack(), LIGHT, (pose, buffer) -> {
				for (int i = 0; i < 3; i++) {
					curtain(pose, buffer, curtains * (1.0F - i * 0.22F), time, i);
				}
			});
		}
	}

	private static void bow(final PoseStack.Pose pose, final VertexConsumer buffer, final float bright, final double height, final double side) {
		Vec3 middle = new Vec3(side * FAR * 0.85, height, -FAR * 0.53);
		Vec3 across = new Vec3(middle.z, 0.0, -middle.x).normalize();
		for (int band = -1; band <= BOW.length; band++) {
			// a soft edge outside and inside
			int rgb = BOW[Math.clamp(band, 0, BOW.length - 1)];
			float outer = band == -1 ? 0.0F : 0.34F * bright;
			float inner = band == BOW.length ? 0.0F : 0.34F * bright;
			double from = RADIUS - band * BAND;
			for (int i = 0; i < PARTS; i++) {
				Vec3 a = turn(across, Math.PI * i / PARTS);
				Vec3 b = turn(across, Math.PI * (i + 1) / PARTS);
				quad(pose, buffer, middle.add(a.scale(from)), middle.add(b.scale(from)), middle.add(b.scale(from - BAND)), middle.add(a.scale(from - BAND)),
					new int[] {colour(rgb, outer), colour(rgb, outer), colour(rgb, inner), colour(rgb, inner)});
			}
		}
	}

	private static Vec3 turn(final Vec3 across, final double angle) {
		return across.scale(Math.cos(angle)).add(0.0, Math.sin(angle), 0.0);
	}

	private static void curtain(final PoseStack.Pose pose, final VertexConsumer buffer, final float bright, final double time, final int which) {
		Vec3 last = null;
		double lastTall = 0.0;
		float lastGlow = 0.0F;
		for (int i = 0; i <= PARTS; i++) {
			double s = i / (double) PARTS;
			double sway = Math.sin(time * 0.006 + s * 7.0 + which * 2.1) * 9.0 + Math.sin(time * 0.011 + s * 17.0) * 3.0;
			Vec3 foot = new Vec3((s - 0.5) * LONG, 34.0 + which * 7.0 + Math.sin(time * 0.004 + s * 5.0 + which) * 3.0, -52.0 + which * 24.0 + sway);
			double tall = 22.0 * (0.6 + 0.4 * Math.sin(s * 9.0 + time * 0.008 + which));
			float glow = (float) (Math.pow(Math.sin(Math.PI * s), 0.6) * (0.6 + 0.4 * Math.sin(time * 0.02 - s * 23.0 + which * 1.3))) * bright;
			if (last != null) {
				quad(pose, buffer, last, foot, foot.add(0.0, tall, 0.0), last.add(0.0, lastTall, 0.0),
					new int[] {colour(FOOT, 0.5F * lastGlow), colour(FOOT, 0.5F * glow), colour(CROWN, 0.0F), colour(CROWN, 0.0F)});
				// the light gathers along its hem
				quad(pose, buffer, last, foot, foot.add(0.0, tall * 0.25, 0.0), last.add(0.0, lastTall * 0.25, 0.0),
					new int[] {colour(FOOT, 0.35F * lastGlow), colour(FOOT, 0.35F * glow), colour(FOOT, 0.0F), colour(FOOT, 0.0F)});
			}
			last = foot;
			lastTall = tall;
			lastGlow = glow;
		}
	}

	private static void quad(final PoseStack.Pose pose, final VertexConsumer buffer, final Vec3 a, final Vec3 b, final Vec3 c, final Vec3 d, final int[] colours) {
		Vec3[] corners = {a, b, c, d};
		for (int at = 0; at < corners.length; at++) {
			buffer.addVertex(pose, (float) corners[at].x, (float) corners[at].y, (float) corners[at].z).setColor(colours[at]);
		}
	}

	private static int colour(final int rgb, final float alpha) {
		return Math.clamp((int) (alpha * 255.0F), 0, 255) << 24 | rgb;
	}
}
