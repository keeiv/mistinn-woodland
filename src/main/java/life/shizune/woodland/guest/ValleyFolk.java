package life.shizune.woodland.guest;

import life.shizune.woodland.registry.WoodlandSounds;
import net.minecraft.network.chat.Component;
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

/** Anybody to be met in the valley: cannot be hurt or pushed, is never saved, and turns to whoever comes near. */
public abstract class ValleyFolk extends PathfinderMob {
	private int listening;

	protected ValleyFolk(final EntityType<? extends ValleyFolk> type, final Level level) {
		super(type, level);
		this.setPersistenceRequired();
	}

	/** The name its shape, paint and lines go by. */
	public abstract String id();

	/** The note it hums. */
	protected abstract float pitch();

	public boolean dozing() {
		return false;
	}

	/** Somebody has come up to it. */
	protected abstract void met(ServerPlayer player);

	/** What it does with itself, once a second. */
	protected abstract void about(ServerLevel level);

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 7.0F));
		this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
	}

	/** Stands still and attends to somebody for a while. */
	void listen(final Player player) {
		this.listening = 20 * 12;
		this.getNavigation().stop();
		this.getLookControl().setLookAt(player);
	}

	/** Hums its one note. */
	public void hum(final float volume) {
		this.level().playSound(null, this.getX(), this.getEyeY(), this.getZ(), WoodlandSounds.HUM, SoundSource.NEUTRAL, volume, this.pitch());
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.listening > 0) {
			this.listening--;
		} else if (this.tickCount % 20 == 0) {
			this.about(level);
		}
	}

	@Override
	protected InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		if (player instanceof ServerPlayer visitor && hand == InteractionHand.MAIN_HAND) {
			this.listen(player);
			this.met(visitor);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public Component getName() {
		return Component.translatable("guest.woodland." + this.id());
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
