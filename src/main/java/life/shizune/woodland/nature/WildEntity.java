package life.shizune.woodland.nature;

import life.shizune.woodland.guest.Happenings;
import life.shizune.woodland.guest.Mending;
import life.shizune.woodland.registry.WoodlandEntities;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.ValleyShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Something about the valley that can be picked up: an insect going its way, or a find or a material lying where the
 * wind left it. An insect is not chased. Come near at a stride and it is gone; stand still and it comes to see what
 * you are, and will sit on an open hand.
 */
public final class WildEntity extends Entity {
	private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(WildEntity.class, EntityDataSerializers.ITEM_STACK);
	private static final double NOTICE = 4.5;
	/** How long somebody must be calm before an insect grows curious. */
	private static final int TRUST = 30;

	/** Presses until a patch of loose earth gives up what it has. */
	private static final int DEEP = 3;

	private @Nullable Species species;
	private Vec3 home = Vec3.ZERO;
	private Vec3 goal = Vec3.ZERO;
	private int rest;
	private int fleeing;
	/** How often the hand has gone into the earth. */
	private int dug;

	public WildEntity(final EntityType<WildEntity> type, final Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	/** One of the named things, at a place it would be. */
	public static WildEntity of(final ServerLevel level, final Species species, final ItemStack stack, final Vec3 at) {
		WildEntity wild = material(level, stack, at);
		wild.species = species;
		return wild;
	}

	public static WildEntity material(final ServerLevel level, final ItemStack stack, final Vec3 at) {
		WildEntity wild = new WildEntity(WoodlandEntities.WILD, level);
		wild.entityData.set(ITEM, stack);
		wild.snapTo(at.x, at.y, at.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
		wild.home = at;
		wild.goal = at;
		return wild;
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		builder.define(ITEM, ItemStack.EMPTY);
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 2);
	}

	/** Which of the named things it is; null for materials, and on the client. */
	public @Nullable Species species() {
		return this.species;
	}

	public ItemStack item() {
		return this.entityData.get(ITEM);
	}

	/** How it goes about; what lies still has no species on the client, so the item is asked. */
	public Species.Move move() {
		String id = BuiltInRegistries.ITEM.getKey(this.item().getItem()).getPath();
		return Species.exists(id) ? Species.of(id).move() : Species.Move.LIE;
	}

	@Override
	public void tick() {
		super.tick();
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		Player near = level.getNearestPlayer(this, 64.0);
		if (near == null || this.tickCount > 20 * 60 * 8 || this.fleeing > 70) {
			this.discard();
			return;
		}
		Species.Move move = this.move();
		if (move == Species.Move.SUNK && this.tickCount % 24 == 0) {
			// what breathes down there can be told from above
			level.sendParticles(ParticleTypes.BUBBLE, this.getX(), this.getY() + 0.4, this.getZ(), 4, 0.1, 0.2, 0.1, 0.02);
			level.sendParticles(ParticleTypes.BUBBLE_POP, this.getX(), ValleyShape.WATER + 1.0, this.getZ(), 3, 0.15, 0.0, 0.15, 0.01);
		}
		if (this.still()) {
			return;
		}
		if (this.fleeing > 0) {
			this.fleeing++;
		} else if (near instanceof ServerPlayer player && !player.isSpectator() && this.distanceTo(player) < NOTICE) {
			int calm = Calm.ticks(player);
			if (calm == 0) {
				this.flee(player);
			} else if (calm > TRUST && move == Species.Move.FLUTTER) {
				// near the hand, a little in front of the eyes
				this.goal = player.getEyePosition().add(player.getLookAngle().scale(1.3)).add(0.0, -0.35, 0.0);
				this.rest = 0;
			}
		}
		this.step(level, move);
	}

	private void flee(final Player from) {
		this.fleeing = 1;
		this.rest = 0;
		Vec3 away = this.position().subtract(from.position()).multiply(1.0, 0.0, 1.0).normalize();
		this.goal = this.position().add(away.scale(16.0)).add(0.0, this.move() == Species.Move.FLUTTER ? 8.0 : 0.0, 0.0);
	}

	private void step(final ServerLevel level, final Species.Move move) {
		if (this.rest > 0) {
			this.rest--;
			return;
		}
		Vec3 to = this.goal.subtract(this.position());
		if (to.length() < 0.3) {
			this.rest = this.fleeing > 0 ? 0 : 20 + this.random.nextInt(move == Species.Move.FLUTTER ? 60 : 120);
			Vec3 next = this.home.add(this.random.nextGaussian() * 2.2, 0.0, this.random.nextGaussian() * 2.2);
			double ground = move == Species.Move.SKATE ? this.home.y : level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Mth.floor(next.x), Mth.floor(next.z));
			if (move == Species.Move.SKATE && level.getFluidState(BlockPos.containing(next.x, this.home.y - 0.5, next.z)).isEmpty() || Math.abs(ground - this.home.y) > 4.0) {
				next = this.home;
				ground = this.home.y;
			}
			this.goal = new Vec3(next.x, ground + (move == Species.Move.FLUTTER ? 0.4 + this.random.nextDouble() * 1.8 : 0.0), next.z);
			return;
		}
		double pace = switch (move) {
			case FLUTTER -> 0.075;
			case HOP, SKATE -> 0.14;
			default -> 0.025;
		} * (this.fleeing > 0 ? 3.2 : 1.0);
		Vec3 stride = to.normalize().scale(Math.min(pace, to.length()));
		double lift = move == Species.Move.FLUTTER ? Mth.sin(this.tickCount * 0.35F) * 0.03 : 0.0;
		this.setPos(this.getX() + stride.x, this.getY() + stride.y + lift, this.getZ() + stride.z);
		this.setYRot((float) (Mth.atan2(stride.z, stride.x) * Mth.RAD_TO_DEG) - 90.0F);
	}

	/** It lies where it is, on land or under water. */
	private boolean still() {
		return this.move() == Species.Move.LIE || this.move() == Species.Move.SUNK;
	}

	/** A few presses, and there is something in it. */
	private void dig(final ServerPlayer digger, final ServerLevel level) {
		BlockState earth = level.getBlockState(this.blockPosition().below());
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, earth.isAir() ? Blocks.DIRT.defaultBlockState() : earth), this.getX(), this.getY() + 0.1, this.getZ(), 10, 0.2,
			0.05, 0.2, 0.05);
		level.playSound(null, this.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 0.8F, 0.8F + 0.15F * this.dug);
		if (++this.dug >= DEEP) {
			this.discard();
			level.playSound(null, this.blockPosition(), SoundEvents.DECORATED_POT_HIT, SoundSource.PLAYERS, 0.7F, 1.4F);
			Mending.dig(digger);
		}
	}

	@Override
	public InteractionResult interact(final Player player, final InteractionHand hand, final Vec3 location) {
		if (player instanceof ServerPlayer catcher && this.level() instanceof ServerLevel level && !this.isRemoved()) {
			if (this.item().is(WoodlandItems.LOOSE_EARTH)) {
				this.dig(catcher, level);
				return InteractionResult.SUCCESS;
			}
			if (!this.still() && Calm.ticks(catcher) == 0) {
				this.flee(catcher);
				catcher.sendSystemMessage(Component.translatable("message.woodland.too_quick"), true);
				return InteractionResult.SUCCESS;
			}
			ItemStack caught = this.item().copy();
			if (this.move() == Species.Move.LIE && Happenings.today(level) == Happenings.Kind.WINDY) {
				Valley.change(catcher, l -> l.with("blown", l.count("blown") + 1));
			}
			this.discard();
			level.playSound(null, this.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3F, 0.9F + this.random.nextFloat() * 0.3F);
			Naming.caught(catcher, caught, this.species);
		}
		return InteractionResult.SUCCESS;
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
