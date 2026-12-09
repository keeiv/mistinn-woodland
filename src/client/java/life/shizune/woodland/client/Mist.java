package life.shizune.woodland.client;

import life.shizune.woodland.client.film.OpeningFilm;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.FogEdge;
import life.shizune.woodland.world.Isle;
import life.shizune.woodland.world.Isles;
import life.shizune.woodland.world.Zone;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * The fog as it is seen. Where the bell carries the air is clear for a good way; towards the edge it closes in, and
 * past it there is nothing but white. Before the bell first rings it stands close round the clearing.
 */
public final class Mist {
	/** How far one sees at the very edge, and deep inside a part of the valley. */
	private static final float NEAR = 16.0F;
	private static final float FAR = 76.0F;
	/** How far one sees before the bell has rung. */
	private static final float SILENT = 26.0F;
	/** How near the ridge the fog begins for somebody in creative or watching. */
	private static final double RIDGE_NEAR = 24.0;

	/** How far one sees from the middle of an isle: past its shore, and never to another. */
	private static final float SEA = 92.0F;

	private static final Vector3fc NIGHT = new Vector3f(0.075F, 0.105F, 0.18F);

	private static float end = -1.0F;
	/** How far into a roofed room one is, from nought outside to one inside. */
	private static float roofed;
	/** How high a ceiling may be and still keep the fog out. */
	private static final int ROOF = 6;
	/** How far one sees with the fog gone, as it thins on coming in. */
	private static final float INDOORS = 160.0F;

	private Mist() {
	}

	static void clear() {
		end = -1.0F;
	}

	/** For those who may climb out of the valley it stays clear, until the ridge at the end of the map is near. */
	private static void ridge(final FogData fog, final double left) {
		end = -1.0F;
		if (left < RIDGE_NEAR) {
			float far = (float) Mth.lerp(Mth.clamp(left / RIDGE_NEAR, 0.0, 1.0), 5.0, FAR * 2.0);
			fog.environmentalStart = Math.min(fog.environmentalStart, far * 0.2F);
			close(fog, far);
		}
	}

	private static void close(final FogData fog, final float far) {
		fog.environmentalEnd = Math.min(fog.environmentalEnd, far);
		fog.renderDistanceStart = Math.min(fog.renderDistanceStart, far * 0.6F);
		fog.renderDistanceEnd = Math.min(fog.renderDistanceEnd, far);
		fog.skyEnd = Math.min(fog.skyEnd, far);
		fog.cloudEnd = Math.min(fog.cloudEnd, far);
	}

	public static void apply(final FogData fog, final Camera camera) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) {
			return;
		}
		Ledger valley = Valley.of(mc.level);
		if (!valley.has("made")) {
			return;
		}
		// a night here is deep blue, never black
		fog.color.set(Math.max(fog.color.x, NIGHT.x()), Math.max(fog.color.y, NIGHT.y()), Math.max(fog.color.z, NIGHT.z()), fog.color.w);
		OpeningFilm film = OpeningFilm.current();
		if (film != null) {
			// the opening comes down through the fog, and it opens out before the picture
			close(fog, film.fog(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)));
			fog.environmentalStart = Math.min(fog.environmentalStart, 4.0F);
			return;
		}
		if (Isles.here(mc.level)) {
			double left = -Isle.at(camera.position().x).outside(camera.position().x, camera.position().z);
			close(fog, (float) Mth.lerp(Mth.clamp(left / Isle.REACH, 0.0, 1.0), NEAR, SEA));
			fog.environmentalStart = Math.min(fog.environmentalStart, SEA * 0.2F);
			end = -1.0F;
			return;
		}
		if (mc.player.isCreative() || mc.player.isSpectator()) {
			ridge(fog, -FogEdge.beyond(mc.player, camera.position().x, camera.position().z));
			return;
		}
		double outside = Zone.outside(camera.position().x, camera.position().z, Valley.parts(valley));
		float inside = (float) Mth.clamp(-outside / 22.0, 0.0, 1.0);
		float want = outside > 0.0 ? (float) Math.max(2.5, NEAR - outside * 3.0) : Mth.lerp(inside, NEAR, FAR);
		want = valley.has(Valley.RUNG) ? want + Math.min(30.0F, 5.0F * Valley.parts(valley)) * inside : Math.min(want, SILENT);
		// it draws back like a sheet, over a few seconds
		end = end < 0.0F ? want : end + (want - end) * 0.012F;
		// under a roof there is no fog in the room: it thins over a moment on coming in, and gathers again on going out
		roofed += ((roofed(mc.level, camera.position()) ? 1.0F : 0.0F) - roofed) * 0.06F;
		if (roofed > 0.99F) {
			return;
		}
		float seen = Mth.lerp(roofed, end, INDOORS);
		fog.environmentalStart = Math.min(fog.environmentalStart, seen * 0.25F);
		close(fog, seen);
	}

	/** Whether something solid, not leaves, is over the eyes within a few blocks: a ceiling, not a tree. */
	public static boolean roofed(final Level level, final Vec3 eyes) {
		BlockPos.MutableBlockPos at = BlockPos.containing(eyes).mutable();
		for (int up = 1; up <= ROOF; up++) {
			BlockState over = level.getBlockState(at.move(Direction.UP));
			if (!over.is(BlockTags.LEAVES) && over.isFaceSturdy(level, at, Direction.DOWN)) {
				return true;
			}
		}
		return false;
	}
}
