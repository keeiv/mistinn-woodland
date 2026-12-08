package life.shizune.woodland.home;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 影燈. A lamp that throws what the notebook remembers on the walls around it: everything whose word is back drifts by
 * as a shadow, and tells its name to whoever looks at it long enough.
 */
public final class ShadowLampBlock extends HomeBlock implements EntityBlock {
	/** How many shadows it throws at once. */
	public final int many;
	/** How far off a wall may be. */
	public final double reach;

	public ShadowLampBlock(final Properties properties, final int many, final double reach) {
		super(properties, 10, 14);
		this.many = many;
		this.reach = reach;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new ShadowLampEntity(pos, state);
	}
}
