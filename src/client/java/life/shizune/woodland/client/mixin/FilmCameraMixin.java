package life.shizune.woodland.client.mixin;

import life.shizune.woodland.client.film.OpeningFilm;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** While the opening plays the view is the film's: placed by it, turned on what it watches, with its own lens. */
@Mixin(Camera.class)
public abstract class FilmCameraMixin {
	@Shadow
	protected abstract void setPosition(Vec3 position);

	@Shadow
	protected abstract void setRotation(float yaw, float pitch);

	/** The player's head is turned where the film has them look, before the view is set up from it. */
	@Inject(method = "update", at = @At("HEAD"))
	private void woodland$pose(final DeltaTracker deltaTracker, final CallbackInfo ci) {
		OpeningFilm film = OpeningFilm.current();
		Minecraft mc = Minecraft.getInstance();
		if (film == null || mc.player == null) {
			return;
		}
		float[] pose = film.pose(deltaTracker.getGameTimeDeltaPartialTick(false));
		mc.player.setYRot(pose[0]);
		mc.player.yRotO = pose[0];
		mc.player.setYHeadRot(pose[0]);
		mc.player.yHeadRotO = pose[0];
		mc.player.setYBodyRot(pose[0]);
		mc.player.setXRot(pose[1]);
		mc.player.xRotO = pose[1];
	}

	@Inject(method = "update", at = @At("TAIL"))
	private void woodland$film(final DeltaTracker deltaTracker, final CallbackInfo ci) {
		OpeningFilm film = OpeningFilm.current();
		if (film == null) {
			return;
		}
		float partial = deltaTracker.getGameTimeDeltaPartialTick(false);
		Vec3 eye = film.eye(partial);
		Vec3 look = film.look(partial).subtract(eye);
		this.setPosition(eye);
		this.setRotation((float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90.0F,
			(float) -Math.toDegrees(Math.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z))));
	}

	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void woodland$lens(final float partial, final CallbackInfoReturnable<Float> cir) {
		OpeningFilm film = OpeningFilm.current();
		if (film != null) {
			cir.setReturnValue(film.fov(partial));
		}
	}
}
