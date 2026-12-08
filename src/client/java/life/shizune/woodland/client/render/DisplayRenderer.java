package life.shizune.woodland.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.woodland.home.DisplayBlock;
import life.shizune.woodland.home.DisplayEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Whatever lies on a stand, turning slowly so that it can be seen from everywhere. */
public final class DisplayRenderer implements BlockEntityRenderer<DisplayEntity, DisplayRenderer.State> {
	private static final float TURN = 1.2F;
	private final ItemModelResolver models;

	/** What is drawn. */
	public static final class State extends BlockEntityRenderState {
		private final ItemStackRenderState item = new ItemStackRenderState();
		private float turn;
		private float rest;
	}

	public DisplayRenderer(final BlockEntityRendererProvider.Context context) {
		this.models = context.itemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final DisplayEntity display, final State state, final float partial, final Vec3 camera,
		final ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
		BlockEntityRenderer.super.extractRenderState(display, state, partial, camera, breaking);
		state.turn = (Math.floorMod(display.getLevel().getGameTime(), 3600L) + partial) * TURN;
		state.rest = display.getBlockState().getBlock() instanceof DisplayBlock block ? block.rest / 16.0F : 1.0F;
		this.models.updateForTopItem(state.item, display.shown(), ItemDisplayContext.GROUND, display.getLevel(), null, 0);
	}

	@Override
	public void submit(final State state, final PoseStack pose, final SubmitNodeCollector nodes, final CameraRenderState camera) {
		if (state.item.isEmpty()) {
			return;
		}
		pose.pushPose();
		pose.translate(0.5F, state.rest + 0.05F, 0.5F);
		pose.rotateDegrees(Axis.YP, state.turn);
		pose.scale(1.3F, 1.3F, 1.3F);
		state.item.submit(pose, nodes, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
	}
}
