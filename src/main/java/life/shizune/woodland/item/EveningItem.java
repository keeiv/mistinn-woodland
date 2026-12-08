package life.shizune.woodland.item;

import life.shizune.woodland.guest.Evening;
import life.shizune.woodland.guest.Evenings;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.registry.WoodlandSounds;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Something to ring the bell with at tea, for an evening of its own. By itself it is good for a small pleasure too. */
public final class EveningItem extends Item {
	private final Evening evening;

	public EveningItem(final Properties properties, final Evening evening) {
		super(properties);
		this.evening = evening;
	}

	public Evening evening() {
		return this.evening;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (!(player instanceof ServerPlayer who) || !(level instanceof ServerLevel server)) {
			return InteractionResult.SUCCESS;
		}
		ItemStack stack = player.getItemInHand(hand);
		Vec3 front = player.getEyePosition().add(player.getLookAngle().scale(0.9)).add(0.0, -0.2, 0.0);
		switch (this.evening) {
			case BOATS -> {
				BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
				if (hit.getType() == HitResult.Type.BLOCK && level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
					Evenings.launch(server, new Vec3(hit.getLocation().x, hit.getBlockPos().getY() + 0.9, hit.getLocation().z));
					stack.consume(1, player);
				}
			}
			case SPARKS -> {
				for (int i = 0; i < 4; i++) {
					Evenings.sparkle(server, front);
				}
				level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 0.25F, 1.5F);
			}
			case SNOW -> {
				server.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getEyeY() + 1.2, player.getZ(), 14, 0.8, 0.3, 0.8, 0.0);
				level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
			}
			case LEAVES -> {
				server.sendParticles(ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xFFE07A2E), player.getX(), player.getEyeY() + 1.0, player.getZ(), 6, 0.7, 0.2, 0.7, 0.0);
				level.playSound(null, player.blockPosition(), SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.PLAYERS, 0.6F, 1.2F);
			}
			case SONG -> {
				GuestKind note = GuestKind.values()[who.getRandom().nextInt(GuestKind.values().length)];
				level.playSound(null, player.blockPosition(), WoodlandSounds.HUM, SoundSource.PLAYERS, 0.8F, note.pitch);
				server.sendParticles(ParticleTypes.NOTE, player.getX(), player.getEyeY() + 0.6, player.getZ(), 1, 0.2, 0.1, 0.2, 1.0);
			}
		}
		player.getCooldowns().addCooldown(stack, 10);
		return InteractionResult.SUCCESS;
	}
}
