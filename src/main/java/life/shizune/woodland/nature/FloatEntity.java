package life.shizune.woodland.nature;

import life.shizune.woodland.item.ReedRodItem;
import life.shizune.woodland.registry.WoodlandEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A float on a line: thrown out, it rides the water until a fish takes it under or it is drawn in. */
public final class FloatEntity extends Entity {
	private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(FloatEntity.class, EntityDataSerializers.INT);
	/** How far a line reaches before it slips. */
	private static final double LINE = 24.0;

	private @Nullable ShadowEntity fish;
	/** Pushes the float down for a moment: lightly at a nibble, right under at a bite. */
	private double tug;

	public FloatEntity(final EntityType<FloatEntity> type, final Level level) {
		super(type, level);
	}

	public FloatEntity(final Player owner) {
		this(WoodlandEntities.FLOAT, owner.level());
		this.entityData.set(OWNER, owner.getId());
		Vec3 look = owner.getLookAngle();
		this.setPos(owner.getEyePosition().add(look.scale(0.6)));
		this.setDeltaMovement(look.scale(0.62).add(0.0, 0.22, 0.0));
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 2);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		builder.define(OWNER, 0);
	}

	public @Nullable Player owner() {
		return this.level().getEntity(this.entityData.get(OWNER)) instanceof Player player ? player : null;
	}

	/** The fish that has noticed this float, if any. */
	public @Nullable ShadowEntity fish() {
		return this.fish != null && this.fish.isRemoved() ? null : this.fish;
	}

	void fish(final @Nullable ShadowEntity next) {
		this.fish = next;
	}

	void tug(final double depth) {
		this.tug = depth;
	}

	/** Whether it lies on water, where a fish can see it. */
	public boolean afloat() {
		return !this.level().getFluidState(BlockPos.containing(this.getX(), this.getY() - 0.1, this.getZ())).isEmpty();
	}

	@Override
	public void tick() {
		super.tick();
		Player owner = this.owner();
		if (!this.level().isClientSide() && (owner == null || !owner.isAlive() || owner.distanceTo(this) > LINE || !ReedRodItem.holds(owner))) {
			this.discard();
			return;
		}
		Vec3 motion = this.getDeltaMovement();
		BlockPos pos = this.blockPosition();
		FluidState fluid = this.level().getFluidState(pos);
		double surface = fluid.isEmpty() ? Double.NEGATIVE_INFINITY : pos.getY() + fluid.getHeight(this.level(), pos);
		if (this.getY() < surface) {
			double depth = surface - this.tug - 0.08 - this.getY();
			motion = new Vec3(motion.x * 0.6, motion.y * 0.5 + depth * 0.25, motion.z * 0.6);
			this.tug *= 0.86;
		} else {
			motion = this.onGround() ? motion.scale(0.4) : motion.add(0.0, -0.04, 0.0);
		}
		this.setDeltaMovement(motion);
		this.move(MoverType.SELF, motion);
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
