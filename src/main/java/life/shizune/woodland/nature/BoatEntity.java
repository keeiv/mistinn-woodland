package life.shizune.woodland.nature;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A paper boat with a light in it. It drifts about for some minutes, and then it is paper again. */
public final class BoatEntity extends Entity {
	private static final int BURNS = 20 * 60 * 4;

	public BoatEntity(final EntityType<BoatEntity> type, final Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 2);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		// nothing to tell
	}

	@Override
	public void tick() {
		super.tick();
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		if (this.tickCount > BURNS) {
			this.discard();
			return;
		}
		// turns slowly, and away from any bank
		float turn = this.getYRot() + Mth.sin((this.tickCount + this.getId() * 31) * 0.013F) * 0.8F;
		double x = this.getX() - Mth.sin(turn * Mth.DEG_TO_RAD) * 0.012;
		double z = this.getZ() + Mth.cos(turn * Mth.DEG_TO_RAD) * 0.012;
		boolean water = !level.getFluidState(BlockPos.containing(x - Mth.sin(turn * Mth.DEG_TO_RAD) * 0.5, this.getY() - 0.5, z + Mth.cos(turn * Mth.DEG_TO_RAD) * 0.5)).isEmpty();
		if (water) {
			this.setPos(x, this.getY(), z);
			this.setYRot(turn);
		} else {
			this.setYRot(turn + 4.0F);
		}
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		// never saved
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		// never saved
	}
}
