package life.shizune.woodland.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.woodland.draw.ClothBlock;
import life.shizune.woodland.draw.ClothEntity;
import life.shizune.woodland.draw.Drawing;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Lays a drawing over a cloth on the floor or on a wall. */
public final class ClothRenderer implements BlockEntityRenderer<ClothEntity, ClothRenderer.State> {
	private static final float OFF = 0.55F / 16.0F;

	/** What is drawn. */
	public static final class State extends BlockEntityRenderState {
		private Drawing drawing = Drawing.BLANK;
		private Direction facing = Direction.NORTH;
		private boolean hung;
	}

	public ClothRenderer(final BlockEntityRendererProvider.Context context) {
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final ClothEntity cloth, final State state, final float partial, final Vec3 camera, final ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
		BlockEntityRenderer.super.extractRenderState(cloth, state, partial, camera, breaking);
		state.drawing = cloth.drawing();
		state.facing = cloth.getBlockState().getValue(ClothBlock.FACING);
		state.hung = cloth.getBlockState().getValue(ClothBlock.HUNG);
	}

	@Override
	public void submit(final State state, final PoseStack pose, final SubmitNodeCollector nodes, final CameraRenderState camera) {
		// as seen by whoever put it there: they look the other way
		Vector3f ahead = new Vector3f(state.facing.getOpposite().getUnitVec3f());
		Vector3f right = new Vector3f(state.facing.getOpposite().getClockWise().getUnitVec3f());
		Vector3f above = new Vector3f(0.0F, 1.0F, 0.0F);
		Vector3f up = state.hung ? above : ahead;
		Vector3f out = state.hung ? new Vector3f(ahead).negate() : above;
		Vector3f corner = new Vector3f(0.5F).sub(new Vector3f(right).mul(0.5F)).sub(new Vector3f(up).mul(0.5F)).sub(new Vector3f(out).mul(0.5F - OFF));
		Drawings.square(pose, nodes, Drawings.picture(state.drawing), corner, right, up, out, state.lightCoords, OverlayTexture.NO_OVERLAY);
	}
}
