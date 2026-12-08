package life.shizune.woodland.home;

import life.shizune.woodland.registry.WoodlandEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What somebody sitting down is held by. It is never seen, and goes when they get up or the seat is taken away. */
public final class SeatEntity extends Entity {
	public SeatEntity(final EntityType<SeatEntity> type, final Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	/** Sits somebody down, unless somebody is there already. */
	static void sit(final ServerLevel level, final BlockPos pos, final double height, final float facing, final Player player) {
		if (!level.getEntitiesOfClass(SeatEntity.class, new AABB(pos)).isEmpty()) {
			return;
		}
		SeatEntity seat = new SeatEntity(WoodlandEntities.SEAT, level);
		seat.snapTo(pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5, facing, 0.0F);
		if (level.addFreshEntity(seat)) {
			player.startRiding(seat);
		}
	}

	/** Whoever sits down looks the way the seat does. */
	@Override
	protected void addPassenger(final Entity passenger) {
		super.addPassenger(passenger);
		passenger.setYRot(this.getYRot());
		passenger.setYHeadRot(this.getYRot());
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide() && (this.getPassengers().isEmpty() || !(this.level().getBlockState(this.blockPosition()).getBlock() instanceof SeatBlock))) {
			this.ejectPassengers();
			this.discard();
		}
	}

	@Override
	public Vec3 getDismountLocationForPassenger(final LivingEntity passenger) {
		// off the front of the seat, or on top of it when there is no room there
		Vec3 front = this.position().add(Vec3.directionFromRotation(0.0F, this.getYRot()).scale(0.9));
		Vec3 floor = new Vec3(front.x, this.blockPosition().getY(), front.z);
		boolean room = this.level().noCollision(passenger, passenger.getDimensions(passenger.getPose()).makeBoundingBox(floor));
		return room ? floor : new Vec3(this.getX(), this.blockPosition().getY() + 1.0, this.getZ());
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		return false;
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		// nothing to tell
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		// nothing to keep
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		// nothing to keep
	}
}
