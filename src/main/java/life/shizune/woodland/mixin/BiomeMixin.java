package life.shizune.woodland.mixin;

import life.shizune.woodland.time.Season;
import life.shizune.woodland.time.Turning;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** In the valley it snows in winter and only then, and the water never freezes over. */
@Mixin(Biome.class)
public abstract class BiomeMixin {
	@Inject(method = "warmEnoughToRain", at = @At("HEAD"), cancellable = true)
	private void woodland$season(final BlockPos pos, final int seaLevel, final CallbackInfoReturnable<Boolean> cir) {
		Season season = Turning.now();
		if (season != null) {
			cir.setReturnValue(season != Season.WINTER);
		}
	}

	@Inject(method = "shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Z)Z", at = @At("HEAD"), cancellable = true)
	private void woodland$open(final LevelReader level, final BlockPos pos, final boolean checkNeighbors, final CallbackInfoReturnable<Boolean> cir) {
		if (Turning.now() != null) {
			cir.setReturnValue(false);
		}
	}
}
