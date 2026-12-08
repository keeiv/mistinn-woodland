package life.shizune.woodland.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.nature.BoatEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

/** Draws a paper boat from its item picture, twice crosswise and lit from within. */
public final class BoatRenderer extends EntityRenderer<BoatEntity, BoatRenderer.State> {
	/** What the renderer needs to know of one. */
	public static final class State extends EntityRenderState {
		float turn;
		float bob;
	}

	private static final Identifier TEXTURE = Woodland.id("textures/item/paper_boat_lantern.png");
	private static final float HALF = 0.32F;

	public BoatRenderer(final EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final BoatEntity boat, final State state, final float partialTicks) {
		super.extractRenderState(boat, state, partialTicks);
		state.turn = boat.getYRot(partialTicks);
		state.bob = Mth.sin((state.ageInTicks + boat.getId() * 17) * 0.07F) * 0.025F - 0.14F;
	}

	@Override
	public void submit(final State state, final PoseStack pose, final SubmitNodeCollector collector, final CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0.0F, state.bob, 0.0F);
		pose.rotate(Axis.YP.rotationDegrees(-state.turn));
		for (int i = 0; i < 2; i++) {
			collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURE), (p, buffer) -> {
				vertex(buffer, p, -HALF, 0.0F, 0.0F, 1.0F);
				vertex(buffer, p, HALF, 0.0F, 1.0F, 1.0F);
				vertex(buffer, p, HALF, HALF * 2.0F, 1.0F, 0.0F);
				vertex(buffer, p, -HALF, HALF * 2.0F, 0.0F, 0.0F);
			});
			pose.rotate(Axis.YP.rotationDegrees(90.0F));
		}
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	private static void vertex(final VertexConsumer buffer, final PoseStack.Pose pose, final float x, final float y, final float u, final float v) {
		buffer.addVertex(pose, x, y, 0.0F).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
	}
}
