package life.shizune.woodland.mixin;

import life.shizune.woodland.world.Keepsafe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Remembers what somebody set down, and the other half of a door or a bed with it. */
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
	@Inject(method = "place", at = @At("RETURN"))
	private void woodland$remember(final BlockPlaceContext context, final CallbackInfoReturnable<InteractionResult> cir) {
		if (cir.getReturnValue().consumesAction() && context.getPlayer() != null) {
			BlockPos pos = context.getClickedPos();
			Keepsafe.mark(context.getLevel(), pos, true);
			if (context.getLevel().getBlockState(pos.above()).is(context.getLevel().getBlockState(pos).getBlock())) {
				Keepsafe.mark(context.getLevel(), pos.above(), true);
			}
		}
	}
}
