package life.shizune.woodland.client.mixin;

import life.shizune.woodland.client.title.ModeSelectScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A new world is always a valley: the world list asks for its mode instead of opening the game's own settings. */
@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldMixin {
	@Inject(method = "openFresh(Lnet/minecraft/client/Minecraft;Ljava/lang/Runnable;)V", at = @At("HEAD"), cancellable = true)
	private static void woodland$askMode(final Minecraft minecraft, final Runnable onClose, final CallbackInfo ci) {
		if (minecraft.gui.screen() instanceof SelectWorldScreen list) {
			ci.cancel();
			minecraft.gui.setScreen(new ModeSelectScreen(list));
		}
	}
}
