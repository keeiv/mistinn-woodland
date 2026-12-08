package life.shizune.woodland.garden;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

/** A can that never runs dry. It waters everything within a step of where it is tipped. */
public final class WateringCanItem extends Item {
	public WateringCanItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		if (context.getLevel() instanceof ServerLevel level) {
			BlockPos middle = level.getBlockState(context.getClickedPos()).hasProperty(FlowerBlock.WATERED) ? context.getClickedPos() : context.getClickedPos().above();
			for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-1, -1, -1), middle.offset(1, 1, 1))) {
				BlockState state = level.getBlockState(pos);
				if (state.hasProperty(FlowerBlock.WATERED) && !state.getValue(FlowerBlock.WATERED)) {
					level.setBlockAndUpdate(pos, state.setValue(FlowerBlock.WATERED, true));
				}
			}
			level.sendParticles(ParticleTypes.SPLASH, middle.getX() + 0.5, middle.getY() + 0.7, middle.getZ() + 0.5, 40, 0.8, 0.2, 0.8, 0.0);
			level.sendParticles(ParticleTypes.FALLING_WATER, middle.getX() + 0.5, middle.getY() + 1.2, middle.getZ() + 0.5, 16, 0.7, 0.2, 0.7, 0.0);
			level.playSound(null, middle, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.8F, 0.8F);
			if (context.getPlayer() != null) {
				context.getPlayer().getCooldowns().addCooldown(context.getItemInHand(), 10);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
