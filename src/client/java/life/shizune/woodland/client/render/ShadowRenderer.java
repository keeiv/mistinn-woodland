package life.shizune.woodland.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.nature.ShadowEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;

/** A fish seen from the bank: its shadow, swaying a little as it swims. */
public final class ShadowRenderer extends EntityRenderer<ShadowEntity, ShadowRenderer.State> {
	/** What the renderer needs to know of one. */
	public static final class State extends EntityRenderState {
		float turn;
		float size;
	}

	public ShadowRenderer(final EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final ShadowEntity shadow, final State state, final float partialTicks) {
		super.extractRenderState(shadow, state, partialTicks);
		state.turn = shadow.getYRot(partialTicks) + Mth.sin((state.ageInTicks + shadow.getId() * 5) * 0.18F) * 7.0F;
		state.size = shadow.size();
	}

	@Override
	public void submit(final State state, final PoseStack pose, final SubmitNodeCollector collector, final CameraRenderState camera) {
		pose.pushPose();
		// lifted to just over the surface, where water does not hide it
		pose.translate(0.0F, 0.36F, 0.0F);
		pose.rotate(Axis.YP.rotationDegrees(-state.turn));
		collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(Woodland.id("textures/entity/fish_shadow.png")), (p, buffer) -> {
			float w = state.size * 0.28F;
			float l = state.size * 0.62F;
			WildRenderer.vertex(buffer, p, state.lightCoords, -w, -l, 0.0F, 1.0F);
			WildRenderer.vertex(buffer, p, state.lightCoords, w, -l, 1.0F, 1.0F);
			WildRenderer.vertex(buffer, p, state.lightCoords, w, l, 1.0F, 0.0F);
			WildRenderer.vertex(buffer, p, state.lightCoords, -w, l, 0.0F, 0.0F);
		});
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}
}
