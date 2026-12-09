package life.shizune.woodland.client.mixin;

import life.shizune.woodland.client.Colours;
import life.shizune.woodland.time.Season;
import life.shizune.woodland.time.Turning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cherries drop petals in spring and leaves in autumn, and keep to themselves the rest of the year. */
@Mixin(UntintedParticleLeavesBlock.class)
public abstract class PetalMixin {
	@Inject(method = "spawnFallingLeavesParticle", at = @At("HEAD"), cancellable = true)
	private void woodland$petals(final Level level, final BlockPos pos, final RandomSource random, final CallbackInfo ci) {
		Season season = Turning.now();
		if ((Object) this != Blocks.CHERRY_LEAVES || season == null || season == Season.SPRING) {
			return;
		}
		ci.cancel();
		if (season == Season.AUTUMN && random.nextInt(3) == 0) {
			ParticleUtils.spawnParticleBelow(level, pos, random, ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, Colours.cherry(pos)));
		}
	}
}
