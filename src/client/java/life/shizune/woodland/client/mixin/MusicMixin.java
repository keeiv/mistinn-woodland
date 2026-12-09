package life.shizune.woodland.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import life.shizune.woodland.client.Tunes;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The valley chooses its own music. */
@Mixin(Minecraft.class)
public abstract class MusicMixin {
	@ModifyReturnValue(method = "getSituationalMusic", at = @At("RETURN"))
	private @Nullable Music woodland$tune(final @Nullable Music chosen) {
		return Tunes.now((Minecraft) (Object) this, chosen);
	}
}
