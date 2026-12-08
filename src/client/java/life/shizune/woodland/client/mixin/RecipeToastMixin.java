package life.shizune.woodland.client.mixin;

import life.shizune.woodland.time.Turning;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In the valley things are made at the bench, and no crafting recipes are announced. */
@Mixin(RecipeToast.class)
public abstract class RecipeToastMixin {
	@Inject(method = "addOrUpdate", at = @At("HEAD"), cancellable = true)
	private static void woodland$hush(final ToastManager toastManager, final RecipeDisplay recipe, final CallbackInfo ci) {
		if (Turning.now() != null) {
			ci.cancel();
		}
	}
}
