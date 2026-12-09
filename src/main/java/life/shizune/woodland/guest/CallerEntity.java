package life.shizune.woodland.guest;

import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** One of those who pass through. Keeps to its spot by the fire, or to its own door once it lives here, with a few steps this way and that. */
public final class CallerEntity extends ValleyFolk {
	private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(CallerEntity.class, EntityDataSerializers.INT);

	public CallerEntity(final EntityType<CallerEntity> type, final Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(KIND, 0);
	}

	public Caller kind() {
		return Caller.values()[this.entityData.get(KIND)];
	}

	void kind(final Caller kind) {
		this.entityData.set(KIND, kind.ordinal());
	}

	@Override
	public String id() {
		return this.kind().id();
	}

	@Override
	protected float pitch() {
		return this.kind().pitch;
	}

	@Override
	protected void met(final ServerPlayer player) {
		Callers.talk(player, this);
	}

	@Override
	protected void about(final ServerLevel level) {
		if (this.getNavigation().isDone() && this.random.nextInt(14) == 0) {
			BlockPos spot = this.kind().settled(Valley.of(level)) ? this.kind().place(Almanac.hour(level)) : Callers.spot(level);
			this.getNavigation().moveTo(spot.getX() + this.random.nextDouble() * 3.0 - 1.0, spot.getY(), spot.getZ() + this.random.nextDouble() * 3.0 - 1.0, 0.8);
		}
	}
}
