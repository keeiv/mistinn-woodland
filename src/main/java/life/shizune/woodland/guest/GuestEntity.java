package life.shizune.woodland.guest;

import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Somebody who lives in the valley. Walks to where the hour has them be. */
public final class GuestEntity extends ValleyFolk {
	private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(GuestEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DOZING = SynchedEntityData.defineId(GuestEntity.class, EntityDataSerializers.BOOLEAN);
	/** After this long on the way somebody whom nobody is watching is simply there. */
	private static final int LATE = 20 * 40;

	private int walking;

	public GuestEntity(final EntityType<GuestEntity> type, final Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(KIND, 0);
		builder.define(DOZING, false);
	}

	public GuestKind kind() {
		return GuestKind.values()[this.entityData.get(KIND)];
	}

	void kind(final GuestKind kind) {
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
	public boolean dozing() {
		return this.entityData.get(DOZING);
	}

	/** Is suddenly somewhere else, and keeps still there. */
	void hide(final BlockPos at) {
		this.getNavigation().stop();
		this.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, this.getYRot(), 0.0F);
	}

	@Override
	protected void met(final ServerPlayer player) {
		Errands.talk(player, this);
	}

	@Override
	protected void about(final ServerLevel level) {
		BlockPos target = Rounds.target(this.kind(), level);
		double far = this.position().distanceTo(Vec3.atBottomCenterOf(target));
		if (far < 1.6) {
			this.walking = 0;
			this.entityData.set(DOZING, Rounds.dozing(this.kind(), Almanac.hour(level)));
			if (Rounds.teaHour(Almanac.hour(level))) {
				this.getLookControl().setLookAt(Vec3.atCenterOf(Places.FIRE));
			} else if (!this.dozing() && Hiding.at(this.kind()) == null) {
				Pastime.at(level, this);
			}
			return;
		}
		this.entityData.set(DOZING, false);
		this.walking += 20;
		if (this.walking > LATE && level.getNearestPlayer(this, 20.0) == null
			&& level.getNearestPlayer(target.getX(), target.getY(), target.getZ(), 20.0, false) == null || this.walking > LATE * 3) {
			this.snapTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, this.getYRot(), 0.0F);
			this.walking = 0;
		} else if (this.getNavigation().isDone()) {
			this.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0);
		}
	}
}
