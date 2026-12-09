package life.shizune.woodland.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.home.PaperWallBlock;
import life.shizune.woodland.home.ShadowLampBlock;
import life.shizune.woodland.home.ShadowLampEntity;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Hall;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.Nullable;

/**
 * Shadows on the walls around a lamp. Each goes round at its own pace and height and lies on whatever solid wall its
 * ray meets, so it bends with the room; on a wall of pages it shows through to the other side.
 */
public final class ShadowLampRenderer implements BlockEntityRenderer<ShadowLampEntity, ShadowLampRenderer.State> {
	/** Ticks one shadow stays before another takes its place. */
	private static final float STAY = 900.0F;
	private static final float FADE = 60.0F;
	private static final float OFF = 0.02F;
	private static final Identifier PAIR = Woodland.id("textures/item/pair_shadow.png");
	private static final int DARK = 0x16232A;
	/** How far off somebody can read a shadow. */
	private static final double READ = 14.0;

	private static @Nullable Component read;
	private static long readAt;

	/** One shadow: its picture, where its middle lies, the way along the wall, its size and how dark it is. */
	private record Thrown(Identifier picture, Vec3 at, Vec3 along, float width, float height, int colour) {
	}

	/** What is drawn. */
	public static final class State extends BlockEntityRenderState {
		private final List<Thrown> thrown = new ArrayList<>();
	}

	public ShadowLampRenderer(final BlockEntityRendererProvider.Context context) {
	}

	/** The shadow somebody is looking at, if any. */
	public static @Nullable Component read() {
		return System.nanoTime() - readAt < 250_000_000L ? read : null;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public void extractRenderState(final ShadowLampEntity lamp, final State state, final float partial, final Vec3 camera, final ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
		BlockEntityRenderer.super.extractRenderState(lamp, state, partial, camera, breaking);
		state.thrown.clear();
		if (!(lamp.getBlockState().getBlock() instanceof ShadowLampBlock block)) {
			return;
		}
		Ledger valley = Valley.of(lamp.getLevel());
		List<Species> back = Species.all().stream().filter(s -> valley.has("name/" + s.id())).toList();
		float time = Math.floorMod(lamp.getLevel().getGameTime(), 1_728_000L) + partial;
		Vec3 look = Minecraft.getInstance().player.getViewVector(partial);
		for (int slot = 0; slot < Math.min(block.many, back.size()); slot++) {
			float own = time + slot * STAY / block.many * 5.0F;
			int turn = (int) (own / STAY);
			Species species = back.get((slot + turn * block.many) % back.size());
			float age = own % STAY;
			float shown = Math.min(1.0F, Math.min(age, STAY - age) / FADE);
			this.cast(lamp, block, state, species, slot, time, shown, camera, look);
		}
		if (block.many > 20 && Hall.stage(valley) > 2) {
			pair(lamp, state, time, camera, look);
		}
	}

	/** Once the hall is whole two more go round it, slowly, along the foot of the walls; they fade before the corners and at the door. */
	private static void pair(final ShadowLampEntity lamp, final State state, final float time, final Vec3 camera, final Vec3 look) {
		double angle = time * 0.0011;
		Vec3 from = Vec3.atLowerCornerWithOffset(lamp.getBlockPos(), 0.5, 0.15, 0.5);
		BlockHitResult wall = wall(lamp.getLevel(), from, from.add(Math.cos(angle) * 12.0, 0.0, Math.sin(angle) * 12.0));
		if (wall == null || !(lamp.getLevel().getBlockState(wall.getBlockPos()).getBlock() instanceof PaperWallBlock)) {
			return;
		}
		Vec3 right = wall.getDirection().getCounterClockWise().getUnitVec3();
		double off = Math.abs(wall.getLocation().subtract(from).dot(right));
		double shown = Math.min(1.0, (4.9 - off) / 0.7);
		if (wall.getDirection() == Direction.NORTH) {
			shown = Math.min(shown, (off - 2.4) / 0.6);
		}
		if (shown <= 0.0) {
			return;
		}
		double turning = -Math.sin(angle) * right.x + Math.cos(angle) * right.z;
		Vec3 along = right.scale(turning > 0.0 ? -1.0 : 1.0);
		int colour = (int) (shown * 190) << 24 | DARK;
		Vec3 at = wall.getLocation().add(0.0, 0.03 * Math.abs(Math.sin(time * 0.12)), 0.0);
		state.thrown.add(new Thrown(PAIR, at.add(wall.getDirection().getUnitVec3().scale(OFF * 1.5)), along, 2.2F, 2.2F, colour));
		state.thrown.add(new Thrown(PAIR, at.subtract(wall.getDirection().getUnitVec3().scale(1.0 + OFF * 1.5)), along, 2.2F, 2.2F, colour));
		Vec3 to = at.subtract(camera);
		double far = to.dot(look);
		if (far > 0.0 && far < READ && to.subtract(look.scale(far)).length() < 0.9) {
			read = Component.translatable("hud.woodland.pair");
			readAt = System.nanoTime();
		}
	}

	private void cast(final ShadowLampEntity lamp, final ShadowLampBlock block, final State state, final Species species, final int slot, final float time, final float shown, final Vec3 camera,
		final Vec3 look) {
		boolean hall = block.many > 20;
		float way = slot % 3 == 0 ? -1.0F : 1.0F;
		float pace = switch (species.move()) {
			case SWIM -> 0.0035F;
			case FLUTTER, HOP -> 0.0048F;
			case SKATE, CRAWL -> 0.0016F;
			case LIE, SUNK -> 0.0007F;
		};
		// the golden angle keeps neighbours apart
		float angle = slot * 2.3999632F + way * pace * time * (0.8F + 0.05F * (slot % 8));
		float rows = hall ? 4.4F : 1.5F;
		float low = hall ? -0.9F : 0.0F;
		float share = species.kind() == Species.Kind.FIND ? 0.08F : species.kind() == Species.Kind.FISH ? 0.12F + 0.4F * (slot * 0.618F % 1.0F) : 0.5F + 0.5F * (slot * 0.618F % 1.0F);
		float bob = species.kind() == Species.Kind.FIND ? 0.0F : Mth.sin(time * 0.03F + slot) * 0.12F;
		Vec3 from = Vec3.atLowerCornerWithOffset(lamp.getBlockPos(), 0.5, 0.5 + low + share * rows + bob, 0.5);
		BlockHitResult wall = wall(lamp.getLevel(), from, from.add(Math.cos(angle) * block.reach, 0.0, Math.sin(angle) * block.reach));
		if (wall == null || wall.getDirection().getAxis().isVertical()) {
			return;
		}
		boolean paper = lamp.getLevel().getBlockState(wall.getBlockPos()).getBlock() instanceof PaperWallBlock;
		if (hall && !paper) {
			return;
		}
		Direction out = wall.getDirection();
		// to the right as seen by somebody in the room
		Vec3 right = out.getCounterClockWise().getUnitVec3();
		float size = (hall ? 1.05F : 0.8F) * (species.kind() == Species.Kind.FIND ? 0.75F : 1.0F);
		float wing = species.move() == Species.Move.FLUTTER ? 0.72F + 0.28F * Mth.sin(time * 0.35F + slot * 2.0F) : 1.0F + 0.06F * Mth.sin(time * 0.16F + slot);
		double turning = -Math.sin(angle) * way * right.x + Math.cos(angle) * way * right.z;
		Vec3 along = right.scale(turning > 0.0 ? -1.0 : 1.0);
		Vec3 at = wall.getLocation();
		int colour = (int) (shown * (hall ? 175 : 130)) << 24 | DARK;
		Identifier picture = Woodland.id("textures/item/" + species.id() + ".png");
		state.thrown.add(new Thrown(picture, at.add(out.getUnitVec3().scale(OFF)), along, size * wing, size, colour));
		if (paper) {
			state.thrown.add(new Thrown(picture, at.subtract(out.getUnitVec3().scale(1.0 + OFF)), along, size * wing, size, colour));
		}
		Vec3 to = at.subtract(camera);
		double far = to.dot(look);
		if (shown > 0.5F && far > 0.0 && far < READ && to.subtract(look.scale(far)).length() < size * 0.45) {
			read = Component.translatable("item.woodland." + species.id());
			readAt = System.nanoTime();
		}
	}

	/** The first solid wall on the way; furniture, panes and open doors let the light by. */
	private static @Nullable BlockHitResult wall(final Level level, final Vec3 from, final Vec3 to) {
		return BlockGetter.traverseBlocks(from, to, level, (l, pos) -> {
			BlockState there = l.getBlockState(pos);
			return there.isSolidRender() ? Shapes.block().clip(from, to, pos) : null;
		}, l -> null);
	}

	@Override
	public void submit(final State state, final PoseStack pose, final SubmitNodeCollector nodes, final CameraRenderState camera) {
		for (Thrown shadow : state.thrown) {
			pose.pushPose();
			pose.translate(shadow.at.x - state.blockPos.getX(), shadow.at.y - state.blockPos.getY(), shadow.at.z - state.blockPos.getZ());
			nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucent(shadow.picture), (p, buffer) -> {
				corner(p, buffer, shadow, -0.5F, -0.5F);
				corner(p, buffer, shadow, 0.5F, -0.5F);
				corner(p, buffer, shadow, 0.5F, 0.5F);
				corner(p, buffer, shadow, -0.5F, 0.5F);
			});
			pose.popPose();
		}
	}

	private static void corner(final PoseStack.Pose pose, final VertexConsumer buffer, final Thrown shadow, final float x, final float y) {
		float reach = x * shadow.width;
		buffer.addVertex(pose, (float) shadow.along.x * reach, y * shadow.height, (float) shadow.along.z * reach).setColor(shadow.colour).setUv(x + 0.5F, 0.5F - y)
			.setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
	}
}
