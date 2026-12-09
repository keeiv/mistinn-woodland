package life.shizune.woodland.client.mixin;

import life.shizune.woodland.client.Poses;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A traveller's gestures, after everything else a body does. */
@Mixin(value = PlayerModel.class, priority = 1100)
public abstract class GestureMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void woodland$gesture(final AvatarRenderState state, final CallbackInfo ci) {
		Poses.traveller((PlayerModel) (Object) this, state);
	}
}
