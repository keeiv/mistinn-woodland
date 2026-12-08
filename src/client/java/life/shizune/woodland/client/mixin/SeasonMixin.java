package life.shizune.woodland.client.mixin;

import life.shizune.woodland.client.Colours;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Grass and leaves wear the season. */
@Mixin(Biome.class)
public abstract class SeasonMixin {
	@Inject(method = "getGrassColor", at = @At("RETURN"), cancellable = true)
	private void woodland$grass(final double x, final double z, final CallbackInfoReturnable<Integer> cir) {
		cir.setReturnValue(Colours.grass(cir.getReturnValueI(), x, z));
	}

	@Inject(method = "getFoliageColor", at = @At("RETURN"), cancellable = true)
	private void woodland$leaves(final CallbackInfoReturnable<Integer> cir) {
		cir.setReturnValue(Colours.leaves(cir.getReturnValueI()));
	}
}
