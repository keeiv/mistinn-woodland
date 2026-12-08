package life.shizune.woodland.client.mixin;

import life.shizune.woodland.client.Umbrellas;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An umbrella is held up with a still arm. */
@Mixin(PlayerModel.class)
public abstract class UmbrellaMixin extends HumanoidModel<AvatarRenderState> {
	@Unique
	private static final float RAISED = -1.0F;

	private UmbrellaMixin(final ModelPart root) {
		super(root);
	}

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void woodland$umbrella(final AvatarRenderState state, final CallbackInfo ci) {
		if (Umbrellas.is(state.rightHandItemStack)) {
			this.rightArm.setRotation(RAISED, 0.0F, 0.0F);
		}
		if (Umbrellas.is(state.leftHandItemStack)) {
			this.leftArm.setRotation(RAISED, 0.0F, 0.0F);
		}
	}
}
