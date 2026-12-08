package life.shizune.woodland.guest;

import life.shizune.woodland.nature.Naming;
import life.shizune.woodland.nature.ShadowEntity;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.nature.WildEntity;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One scrap of fog with a mind of its own. It drifts at somebody's shoulder, and when something without a name is about
 * it leans that way and hums, so that whoever walks with it knows where to look.
 */
public final class MistlingEntity extends Entity {
	private static final EntityDataAccessor<Integer> TINT = SynchedEntityData.defineId(MistlingEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> KEEN = SynchedEntityData.defineId(MistlingEntity.class, EntityDataSerializers.BOOLEAN);
	private static final double SCENT = 14.0;
	private static final double LOST = 20.0;
	private static final int HUM = 70;

	private @Nullable ServerPlayer whose;
	private @Nullable Entity scent;

	public MistlingEntity(final EntityType<MistlingEntity> type, final Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		builder.define(TINT, 0);
		builder.define(KEEN, false);
	}

	void follow(final ServerPlayer player) {
		this.whose = player;
		this.look(Valley.of(player));
	}

	boolean follows(final ServerPlayer player) {
		return this.whose == player;
	}

	/** Takes its name and its colour from what is written about it. */
	void look(final Ledger person) {
		String name = Mistlings.name(person);
		this.setCustomName(name.isEmpty() ? null : Component.literal(name));
		this.entityData.set(TINT, person.count(Mistlings.TINT));
	}

	public int tint() {
		return Mistlings.TINTS.get(Math.floorMod(this.entityData.get(TINT), Mistlings.TINTS.size()));
	}

	/** Whether it has caught wind of something. */
	public boolean keen() {
		return this.entityData.get(KEEN);
	}

	/** A small round sound, and as many puffs. */
	void cheer(final float pitch, final int puffs) {
		if (this.level() instanceof ServerLevel level) {
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.7F, pitch);
			level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.5, this.getZ(), puffs, 0.2, 0.15, 0.2, 0.01);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		if (this.whose == null || this.whose.isRemoved() || this.whose.hasDisconnected() || this.whose.level() != level) {
			this.discard();
			return;
		}
		Ledger person = Valley.of(this.whose);
		boolean along = person.has(Mistlings.OURS) && !person.has(Mistlings.STAYS);
		double far = this.distanceTo(this.whose);
		if (!along && far > 64.0) {
			this.discard();
			return;
		}
		if (this.tickCount % 10 == 0) {
			this.scent = along ? this.sniff(level) : null;
			this.entityData.set(KEEN, this.scent != null);
		}
		if (this.scent != null && this.tickCount % HUM == 0) {
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.35F, 1.6F);
		}
		Vec3 goal = along ? this.beside(this.whose) : Mistlings.place(person);
		if (along && far > LOST) {
			this.snapTo(goal.x, goal.y, goal.z, this.whose.getYRot(), 0.0F);
			return;
		}
		this.drift(goal);
	}

	/** At the left shoulder; a step ahead and to the side where something is. */
	private Vec3 beside(final ServerPlayer player) {
		Vec3 side = Vec3.directionFromRotation(0.0F, player.getYRot() - 62.0F).scale(1.35);
		Vec3 at = player.position().add(side.x, player.isPassenger() ? 0.1 : 0.75, side.z);
		if (this.scent != null) {
			Vec3 to = this.scent.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
			at = player.position().add(to.normalize().scale(Math.min(2.2, to.length()))).add(0.0, 0.9, 0.0);
		}
		return at;
	}

	private void drift(final Vec3 goal) {
		Vec3 to = goal.add(0.0, Mth.sin(this.tickCount * 0.09F) * 0.08, 0.0).subtract(this.position());
		Vec3 stride = to.scale(0.14);
		if (stride.length() > 0.6) {
			stride = stride.normalize().scale(0.6);
		}
		this.setPos(this.position().add(stride));
		Entity at = this.scent == null ? this.whose : this.scent;
		Vec3 facing = to.horizontalDistance() > 1.6 || at == null ? to : at.position().subtract(this.position());
		if (facing.horizontalDistance() > 0.05) {
			this.setYRot(Mth.rotLerp(0.2F, this.getYRot(), (float) (Mth.atan2(facing.z, facing.x) * Mth.RAD_TO_DEG) - 90.0F));
		}
	}

	/** The nearest thing about whose word is still missing. */
	private @Nullable Entity sniff(final ServerLevel level) {
		Entity nearest = null;
		for (Entity entity : level.getEntities(this, this.whose.getBoundingBox().inflate(SCENT, 8.0, SCENT))) {
			Species species = entity instanceof WildEntity wild ? wild.species() : entity instanceof ShadowEntity shadow ? shadow.species() : null;
			if (species != null && Naming.unnamed(level, species) && (nearest == null || this.whose.distanceTo(entity) < this.whose.distanceTo(nearest))) {
				nearest = entity;
			}
		}
		return nearest;
	}

	@Override
	public InteractionResult interact(final Player player, final InteractionHand hand, final Vec3 location) {
		if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer friend && !this.isRemoved()) {
			Mistlings.touched(friend, this, player.getItemInHand(hand));
		}
		return hand == InteractionHand.MAIN_HAND ? InteractionResult.SUCCESS : InteractionResult.PASS;
	}

	@Override
	public boolean isPickable() {
		return !this.isRemoved();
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
