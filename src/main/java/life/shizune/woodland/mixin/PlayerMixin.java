package life.shizune.woodland.mixin;

import life.shizune.woodland.world.Keepsafe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps a hand from starting on a block it may not take away. */
@Mixin(Player.class)
public abstract class PlayerMixin {
	@Inject(method = "blockActionRestricted", at = @At("HEAD"), cancellable = true)
	private void woodland$leave(final Level level, final BlockPos pos, final GameType gameType, final CallbackInfoReturnable<Boolean> cir) {
		if (!Keepsafe.mayTake(level, pos, (Player) (Object) this)) {
			cir.setReturnValue(true);
		}
	}
}
