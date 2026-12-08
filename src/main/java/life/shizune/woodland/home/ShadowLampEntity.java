package life.shizune.woodland.home;

import life.shizune.woodland.registry.WoodlandEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Only there to be drawn: the shadows follow from the hour and the notebook, so nothing is kept. */
public final class ShadowLampEntity extends BlockEntity {
	public ShadowLampEntity(final BlockPos pos, final BlockState state) {
		super(WoodlandEntities.SHADOW_LAMP, pos, state);
	}
}
