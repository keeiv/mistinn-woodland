package life.shizune.woodland.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.nature.FloatEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** A float on the water and the line that holds it. */
public final class FloatRenderer extends EntityRenderer<FloatEntity, FloatRenderer.State> {
	/** What the renderer needs to know of one. */
	public static final class State extends EntityRenderState {
		Vec3 hand = Vec3.ZERO;
	}

	private static final int PIECES = 12;
	private static final int LINE = 0xFFD8D4C0;

	public FloatRenderer(final EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final FloatEntity out, final State state, final float partialTicks) {
		super.extractRenderState(out, state, partialTicks);
		Player owner = out.owner();
		Vec3 tip = out.getPosition(partialTicks);
		if (owner != null) {
			// about where the rod's end is: ahead of the right hand, and a little up
			float turn = owner.getYRot(partialTicks) * Mth.DEG_TO_RAD;
			Vec3 ahead = new Vec3(-Mth.sin(turn), 0.0, Mth.cos(turn));
			Vec3 right = new Vec3(-Mth.cos(turn), 0.0, -Mth.sin(turn));
			tip = owner.getEyePosition(partialTicks).add(ahead.scale(1.0)).add(right.scale(0.42)).add(0.0, 0.12, 0.0);
		}
		state.hand = tip.subtract(out.getPosition(partialTicks));
	}

	@Override
	public void submit(final State state, final PoseStack pose, final SubmitNodeCollector collector, final CameraRenderState camera) {
		pose.pushPose();
		pose.pushPose();
		pose.translate(0.0F, 0.1F, 0.0F);
		pose.rotate(camera.orientation);
		collector.submitCustomGeometry(pose, RenderTypes.entityCutout(Woodland.id("textures/entity/float.png")), (p, buffer) -> {
			for (float[] c : new float[][] {{-0.14F, -0.14F, 0.0F, 1.0F}, {0.14F, -0.14F, 1.0F, 1.0F}, {0.14F, 0.14F, 1.0F, 0.0F}, {-0.14F, 0.14F, 0.0F, 0.0F}}) {
				buffer.addVertex(p, c[0], c[1], 0.0F).setColor(-1).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords)
					.setNormal(p, 0.0F, 1.0F, 0.0F);
			}
		});
		pose.popPose();
		float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
		collector.submitCustomGeometry(pose, RenderTypes.lines(), (p, buffer) -> {
			for (int i = 0; i < PIECES; i++) {
				Vec3 a = along(state.hand, i / (float) PIECES);
				Vec3 b = along(state.hand, (i + 1) / (float) PIECES);
				Vec3 way = b.subtract(a).normalize();
				for (Vec3 end : new Vec3[] {a, b}) {
					buffer.addVertex(p, (float) end.x, (float) end.y, (float) end.z).setColor(LINE).setNormal(p, (float) way.x, (float) way.y, (float) way.z).setLineWidth(width);
				}
			}
		});
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	/** A point on the line, which hangs a little. */
	private static Vec3 along(final Vec3 hand, final float t) {
		return new Vec3(hand.x * t, 0.18 + (hand.y - 0.18) * (t * t + t) * 0.5, hand.z * t);
	}
}
