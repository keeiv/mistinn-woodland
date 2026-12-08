package life.shizune.woodland.guest;

import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Somebody who lives in the valley. Walks to where the hour has them be, and turns to whoever comes near. */
public final class GuestEntity extends PathfinderMob {
	private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(GuestEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DOZING = SynchedEntityData.defineId(GuestEntity.class, EntityDataSerializers.BOOLEAN);
	/** After this long on the way somebody whom nobody is watching is simply there. */
	private static final int LATE = 20 * 40;

	private int walking;
	private int listening;

	public GuestEntity(final EntityType<GuestEntity> type, final Level level) {
		super(type, level);
		this.setPersistenceRequired();
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(KIND, 0);
		builder.define(DOZING, false);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 7.0F));
		this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
	}

	public GuestKind kind() {
		return GuestKind.values()[this.entityData.get(KIND)];
	}

	void kind(final GuestKind kind) {
		this.entityData.set(KIND, kind.ordinal());
	}

	public boolean dozing() {
		return this.entityData.get(DOZING);
	}

	/** Stands still and attends to somebody for a while. */
	void listen(final Player player) {
		this.listening = 20 * 12;
		this.getNavigation().stop();
		this.getLookControl().setLookAt(player);
	}

	/** Hums its one note. */
	public void hum(final float volume) {
		this.level().playSound(null, this.getX(), this.getEyeY(), this.getZ(), WoodlandSounds.HUM, SoundSource.NEUTRAL, volume, this.kind().pitch);
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.listening > 0) {
			this.listening--;
			return;
		}
		if (this.tickCount % 20 != 0) {
			return;
		}
		BlockPos target = Rounds.target(this.kind(), level);
		double far = this.position().distanceTo(Vec3.atBottomCenterOf(target));
		if (far < 1.6) {
			this.walking = 0;
			this.entityData.set(DOZING, Rounds.dozing(this.kind(), Almanac.hour(level)));
			if (Rounds.teaHour(Almanac.hour(level))) {
				this.getLookControl().setLookAt(Vec3.atCenterOf(Places.FIRE));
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

	@Override
	protected InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		if (player instanceof ServerPlayer visitor && hand == InteractionHand.MAIN_HAND) {
			this.listen(player);
			Errands.talk(visitor, this);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public Component getName() {
		return Component.translatable("guest.woodland." + this.kind().id());
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(final double distance) {
		return true;
	}
}
