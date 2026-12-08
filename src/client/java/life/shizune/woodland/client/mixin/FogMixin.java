package life.shizune.woodland.client.mixin;

import life.shizune.woodland.client.Mist;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The valley's fog closes in on whatever fog the world was going to be drawn with. It goes in before other mods' changes
 * (a lower priority): Sodium copies the numbers at the same place, and draws the land with its copy.
 */
@Mixin(value = FogRenderer.class, priority = 500)
public abstract class FogMixin {
	@Inject(method = "setupFog", at = @At("RETURN"))
	private void woodland$mist(final Camera camera, final int renderDistance, final DeltaTracker deltaTracker, final float darken, final ClientLevel level,
		final CallbackInfoReturnable<FogData> cir) {
		Mist.apply(cir.getReturnValue(), camera);
	}
}
