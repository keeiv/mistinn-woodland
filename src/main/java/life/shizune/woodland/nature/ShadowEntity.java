package life.shizune.woodland.nature;

import life.shizune.woodland.registry.WoodlandEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A fish, as it is seen from the bank: a shadow under the water. It drifts about until a float comes down near it,
 * tries it a few times, and then takes it under. Draw the line too early or too late and it is gone.
 */
public final class ShadowEntity extends Entity {
	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(ShadowEntity.class, EntityDataSerializers.FLOAT);
	private static final double SIGHT = 5.0;
	/** How long the float stays under, in ticks. */
	private static final int BITE = 22;

	private Species species = Species.all().iterator().next();
	private @Nullable FloatEntity bait;
	private Vec3 goal = Vec3.ZERO;
	private int tries;
	private int wait;
	private int biting;

	public ShadowEntity(final EntityType<ShadowEntity> type, final Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	public static ShadowEntity of(final ServerLevel level, final Species species, final Vec3 at) {
		ShadowEntity shadow = new ShadowEntity(WoodlandEntities.SHADOW, level);
		shadow.species = species;
		shadow.setPos(at);
		shadow.goal = at;
		shadow.entityData.set(SIZE, 0.6F + (species.price() - 20) * 0.011F);
		return shadow;
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 2);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		builder.define(SIZE, 1.0F);
	}

	public float size() {
		return this.entityData.get(SIZE);
	}

	public Species species() {
		return this.species;
	}

	/** Whether the float is under: now is the moment. */
	public boolean biting() {
		return this.biting > 0;
	}

	@Override
	public void tick() {
		super.tick();
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		if (level.getNearestPlayer(this, 56.0) == null || this.tickCount > 20 * 60 * 8) {
			this.discard();
			return;
		}
		if (this.bait != null && (this.bait.isRemoved() || !this.bait.afloat())) {
			// the line was drawn while it was looking: it does not stay
			this.leave(level);
			return;
		}
		if (this.bait == null) {
			this.look(level);
			if (this.position().distanceTo(this.goal) < 0.3 && this.random.nextInt(50) == 0) {
				this.goal = this.wet(level, this.position().add(this.random.nextGaussian() * 3.0, 0.0, this.random.nextGaussian() * 3.0));
			}
			this.swim(0.03);
		} else {
			this.take(level, this.bait);
		}
	}

	private void look(final ServerLevel level) {
		for (FloatEntity near : level.getEntitiesOfClass(FloatEntity.class, this.getBoundingBox().inflate(SIGHT, 3.0, SIGHT), f -> f.afloat() && f.fish() == null)) {
			near.fish(this);
			this.bait = near;
			this.tries = 1 + this.random.nextInt(4);
			this.wait = 20;
			return;
		}
	}

	private void take(final ServerLevel level, final FloatEntity near) {
		this.goal = new Vec3(near.getX(), this.getY(), near.getZ());
		if (this.biting > 0) {
			near.tug(0.55);
			if (--this.biting == 0) {
				this.leave(level);
			}
			return;
		}
		if (this.position().distanceTo(this.goal) > 0.75) {
			this.swim(0.06);
		} else if (--this.wait <= 0) {
			boolean bite = this.tries-- <= 0;
			near.tug(bite ? 0.6 : 0.16);
			this.biting = bite ? BITE : 0;
			this.wait = 14 + this.random.nextInt(26);
			level.playSound(null, near.blockPosition(), bite ? SoundEvents.FISHING_BOBBER_SPLASH : SoundEvents.BUBBLE_POP, SoundSource.NEUTRAL, bite ? 0.5F : 0.8F, bite ? 1.0F : 1.3F);
			level.sendParticles(bite ? ParticleTypes.SPLASH : ParticleTypes.BUBBLE, near.getX(), near.getY() + 0.2, near.getZ(), bite ? 14 : 4, 0.15, 0.05, 0.15, 0.05);
		}
	}

	private void leave(final ServerLevel level) {
		level.sendParticles(ParticleTypes.BUBBLE, this.getX(), this.getY() + 0.1, this.getZ(), 6, 0.2, 0.0, 0.2, 0.02);
		this.discard();
	}

	private void swim(final double pace) {
		Vec3 to = this.goal.subtract(this.position());
		double far = to.horizontalDistance();
		if (far > 0.05) {
			Vec3 stride = to.normalize().scale(Math.min(pace, far));
			this.setPos(this.getX() + stride.x, this.getY(), this.getZ() + stride.z);
			this.setYRot(Mth.approachDegrees(this.getYRot(), (float) (Mth.atan2(stride.z, stride.x) * Mth.RAD_TO_DEG) - 90.0F, 12.0F));
		}
	}

	/** The spot if it is in the water here, else where it is now. */
	private Vec3 wet(final ServerLevel level, final Vec3 spot) {
		return level.getFluidState(BlockPos.containing(spot)).isEmpty() ? this.position() : spot;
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
