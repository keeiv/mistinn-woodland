package life.shizune.woodland.client;

import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Zone;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.util.Mth;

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

	private static float end = -1.0F;

	private Mist() {
	}

	static void clear() {
		end = -1.0F;
	}

	public static void apply(final FogData fog, final Camera camera) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) {
			return;
		}
		Ledger valley = Valley.of(mc.level);
		if (!valley.has("made") || mc.player.isCreative() || mc.player.isSpectator()) {
			return;
		}
		double outside = Zone.outside(camera.position().x, camera.position().z, Valley.parts(valley));
		float inside = (float) Mth.clamp(-outside / 22.0, 0.0, 1.0);
		float want = outside > 0.0 ? (float) Math.max(2.5, NEAR - outside * 3.0) : Mth.lerp(inside, NEAR, FAR);
		want = valley.has(Valley.RUNG) ? want + Math.min(30.0F, 5.0F * Valley.parts(valley)) * inside : Math.min(want, SILENT);
		// it draws back like a sheet, over a few seconds
		end = end < 0.0F ? want : end + (want - end) * 0.012F;
		fog.environmentalStart = Math.min(fog.environmentalStart, end * 0.25F);
		fog.environmentalEnd = Math.min(fog.environmentalEnd, end);
		fog.renderDistanceStart = Math.min(fog.renderDistanceStart, end * 0.6F);
		fog.renderDistanceEnd = Math.min(fog.renderDistanceEnd, end);
		fog.skyEnd = Math.min(fog.skyEnd, end);
		fog.cloudEnd = Math.min(fog.cloudEnd, end);
	}
}
