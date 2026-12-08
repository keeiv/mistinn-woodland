package life.shizune.woodland.client.mixin;

import life.shizune.woodland.state.Valley;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.WorldBorderRenderer;
import net.minecraft.client.renderer.state.level.WorldBorderRenderState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The valley ends in fog, so the game's own blue wall behind it is never drawn there. */
@Mixin(WorldBorderRenderer.class)
public abstract class BorderMixin {
	@Inject(method = "extract", at = @At("RETURN"))
	private void woodland$unseen(final WorldBorder border, final float partial, final Vec3 camera, final double distance, final WorldBorderRenderState state,
		final CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null && Valley.of(mc.level).has("made")) {
			state.alpha = 0.0;
		}
	}
}
