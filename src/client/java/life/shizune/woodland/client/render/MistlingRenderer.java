package life.shizune.woodland.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.MistlingEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;

/** Draws a mistling: the same way of moving as the guests, a glow of its own, and the colour of what it last ate. */
public final class MistlingRenderer extends EntityRenderer<MistlingEntity, MistlingRenderer.State> {
	private static final Identifier PAINT = Woodland.id("textures/entity/guest/mistling.png");
	private static final String ID = "mistling";
	/** It is never quite dark round a piece of fog. */
	private static final int GLOW = 9;

	private final GuestModel model;

	/** What the renderer needs to know of one. */
	public static final class State extends EntityRenderState {
		private final GuestState body = new GuestState();
		private float turn;
		private int tint = -1;
		private float lean;
	}

	public MistlingRenderer(final EntityRendererProvider.Context context) {
		super(context);
		this.model = new GuestModel(context.bakeLayer(GuestRenderer.layer(ID)), GuestRenderer.names(ID));
		this.shadowRadius = 0.22F;
		this.shadowStrength = 0.5F;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final MistlingEntity mistling, final State state, final float partialTicks) {
		super.extractRenderState(mistling, state, partialTicks);
		state.body.ageInTicks = state.ageInTicks;
		state.turn = mistling.getYRot(partialTicks);
		state.tint = 0xFF000000 | mistling.tint();
		state.lean = mistling.keen() ? 14.0F : 0.0F;
		state.lightCoords = LightCoordsUtil.pack(Math.max(GLOW, LightCoordsUtil.block(state.lightCoords)), LightCoordsUtil.sky(state.lightCoords));
	}

	@Override
	public void submit(final State state, final PoseStack pose, final SubmitNodeCollector collector, final CameraRenderState camera) {
		pose.pushPose();
		pose.rotate(Axis.YP.rotationDegrees(180.0F - state.turn));
		pose.rotate(Axis.XP.rotationDegrees(-state.lean));
		pose.scale(-1.0F, -1.0F, 1.0F);
		pose.translate(0.0F, -1.501F, 0.0F);
		collector.submitModel(this.model, state.body, pose, this.model.renderType(PAINT), state.lightCoords, OverlayTexture.NO_OVERLAY, state.tint, null, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}
}
