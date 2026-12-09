package life.shizune.woodland.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.nature.WildEntity;
import life.shizune.woodland.registry.WoodlandItems;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

/**
 * Draws insects, finds and materials from their item pictures. Wings are the two halves of the picture, folded up and
 * down along the middle; everything else lies flat, a finger's breadth above the ground.
 */
public final class WildRenderer extends EntityRenderer<WildEntity, WildRenderer.State> {
	/** What the renderer needs to know of one. */
	public static final class State extends EntityRenderState {
		Identifier texture = Woodland.id("textures/item/branch.png");
		Species.Move move = Species.Move.LIE;
		float turn;
		float fold;
		float size;
		float hop;
		boolean glows;
	}

	private static final float SIZE = 0.5F;

	public WildRenderer(final EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final WildEntity wild, final State state, final float partialTicks) {
		super.extractRenderState(wild, state, partialTicks);
		String id = BuiltInRegistries.ITEM.getKey(wild.item().getItem()).getPath();
		state.texture = Woodland.id("textures/item/" + (wild.item().isEmpty() ? "branch" : id) + ".png");
		state.move = wild.move();
		state.turn = wild.getYRot(partialTicks);
		state.glows = Species.exists(id) && !Species.of(id).hours().equals("day") && state.move == Species.Move.FLUTTER;
		float age = state.ageInTicks + wild.getId() * 7;
		boolean moving = wild.position().distanceToSqr(wild.xOld, wild.yOld, wild.zOld) > 1.0E-5;
		state.fold = state.move == Species.Move.FLUTTER ? (moving ? 0.25F + 0.75F * (0.5F + 0.5F * Mth.sin(age * 0.9F)) : 0.75F + 0.25F * Mth.sin(age * 0.12F)) * 1.2F : 0.0F;
		state.size = wild.item().is(WoodlandItems.LOOSE_EARTH) ? 1.6F : 1.0F;
		state.hop = state.move == Species.Move.HOP && moving ? Math.abs(Mth.sin(age * 0.35F)) * 0.35F : 0.0F;
	}

	@Override
	public void submit(final State state, final PoseStack pose, final SubmitNodeCollector collector, final CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0.0F, 0.04F + state.hop, 0.0F);
		pose.rotate(Axis.YP.rotationDegrees(-state.turn));
		pose.scale(state.size, 1.0F, state.size);
		// what lies on the sea floor has a little light of its own
		int dim = state.move == Species.Move.SUNK ? LightCoordsUtil.pack(Math.max(9, LightCoordsUtil.block(state.lightCoords)), LightCoordsUtil.sky(state.lightCoords)) : state.lightCoords;
		int light = state.glows ? LightCoordsUtil.FULL_BRIGHT : dim;
		half(state, pose, collector, light, -1.0F);
		half(state, pose, collector, light, 1.0F);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}

	/** One half of the picture, hinged along the middle; the picture's top is the way it goes. */
	private static void half(final State state, final PoseStack pose, final SubmitNodeCollector collector, final int light, final float side) {
		pose.pushPose();
		pose.rotate(Axis.ZP.rotation(side * state.fold));
		collector.submitCustomGeometry(pose, RenderTypes.entityCutout(state.texture), (p, buffer) -> {
			float edge = side * SIZE / 2.0F;
			float u = side > 0.0F ? 0.0F : 1.0F;
			vertex(buffer, p, light, 0.0F, -SIZE / 2.0F, 0.5F, 1.0F);
			vertex(buffer, p, light, edge, -SIZE / 2.0F, u, 1.0F);
			vertex(buffer, p, light, edge, SIZE / 2.0F, u, 0.0F);
			vertex(buffer, p, light, 0.0F, SIZE / 2.0F, 0.5F, 0.0F);
		});
		pose.popPose();
	}

	static void vertex(final VertexConsumer buffer, final PoseStack.Pose pose, final int light, final float x, final float z, final float u, final float v) {
		buffer.addVertex(pose, x, 0.0F, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
	}
}
