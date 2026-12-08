package life.shizune.woodland.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The title bar names the valley, not the base game. */
@Mixin(Minecraft.class)
public abstract class WindowMixin {
	@Inject(method = "createTitle", at = @At("HEAD"), cancellable = true)
	private void woodland$name(final CallbackInfoReturnable<String> cir) {
		cir.setReturnValue(Language.getInstance().has("title.woodland.name") ? I18n.get("title.woodland.name") : "Mistinn: Woodland");
	}
}
