package life.shizune.woodland.client.mixin;

import java.util.List;
import java.util.function.Function;
import life.shizune.woodland.client.title.IntroScreen;
import life.shizune.woodland.client.title.NullMeridianIntroScreen;
import life.shizune.woodland.client.title.TeahouseIntroScreen;
import life.shizune.woodland.client.title.WoodlandPauseScreen;
import life.shizune.woodland.client.title.WoodlandTitleScreen;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Plays the opening once the game has loaded, and puts the valley's title screen and pause menu in the plain ones' place. */
@Mixin(Gui.class)
public abstract class GuiMixin {
	@Inject(method = "addInitialScreens", at = @At("RETURN"))
	private void woodland$opening(final List<Function<Runnable, Screen>> screens, final CallbackInfoReturnable<Boolean> cir) {
		if (IntroScreen.due()) {
			screens.add(TeahouseIntroScreen::new);
			screens.add(NullMeridianIntroScreen::new);
		}
	}

	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen woodland$title(final Screen screen) {
		if (screen != null && WoodlandTitleScreen.replaces(screen)) {
			return new WoodlandTitleScreen();
		}
		return screen != null && WoodlandPauseScreen.replaces(screen) ? new WoodlandPauseScreen() : screen;
	}
}
