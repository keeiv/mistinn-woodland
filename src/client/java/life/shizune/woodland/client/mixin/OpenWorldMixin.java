package life.shizune.woodland.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Lifecycle;
import life.shizune.woodland.world.ValleyGenerator;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.WorldStem;
import net.minecraft.world.level.dimension.LevelStem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A valley opens without the page that asks for a backup because its land is not the game's own. */
@Mixin(WorldOpenFlows.class)
public abstract class OpenWorldMixin {
	@ModifyExpressionValue(method = "openWorldCheckWorldStemCompatibility",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/WorldData;worldGenSettingsLifecycle()Lcom/mojang/serialization/Lifecycle;"))
	private Lifecycle woodland$known(final Lifecycle found, @Local(argsOnly = true) final WorldStem stem) {
		boolean valley = stem.registries().compositeAccess().lookupOrThrow(Registries.LEVEL_STEM)
			.getOptional(LevelStem.OVERWORLD).filter(s -> s.generator() instanceof ValleyGenerator).isPresent();
		return valley ? Lifecycle.stable() : found;
	}
}
