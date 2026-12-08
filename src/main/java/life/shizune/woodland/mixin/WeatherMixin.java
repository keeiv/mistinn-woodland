package life.shizune.woodland.mixin;

import life.shizune.woodland.time.Turning;
import net.minecraft.world.attribute.WeatherAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Rain in the valley takes less of the light away, and snow hardly any. */
@Mixin(WeatherAttributes.class)
public abstract class WeatherMixin {
	@ModifyVariable(method = "addBuiltinLayers", at = @At("HEAD"), argsOnly = true)
	private static WeatherAttributes.WeatherAccess woodland$soften(final WeatherAttributes.WeatherAccess weather) {
		return new WeatherAttributes.WeatherAccess() {
			@Override
			public float rainLevel() {
				return weather.rainLevel() * Turning.gloom();
			}

			@Override
			public float thunderLevel() {
				return weather.thunderLevel() * Turning.gloom();
			}
		};
	}
}
