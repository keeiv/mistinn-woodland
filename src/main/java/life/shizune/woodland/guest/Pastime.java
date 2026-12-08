package life.shizune.woodland.guest;

import life.shizune.woodland.registry.WoodlandSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What people do with their hands while nobody asks anything of them: a small sound and something in the air. */
final class Pastime {
	/** Out of this many seconds, about one is busy. */
	private static final int NOW_AND_THEN = 9;

	private Pastime() {
	}

	/** Once a second while it is where it spends its day. */
	static void at(final ServerLevel level, final GuestEntity guest) {
		RandomSource random = level.getRandom();
		if (random.nextInt(NOW_AND_THEN) != 0 || level.getNearestPlayer(guest, 18.0) == null) {
			return;
		}
		Vec3 hands = guest.position().add(guest.getForward().scale(0.7)).add(0.0, 0.8, 0.0);
		float pitch = 0.9F + random.nextFloat() * 0.25F;
		switch (guest.kind()) {
			case WHORL -> sound(level, guest, WoodlandSounds.PAGE, 0.35F, pitch);
			case BURR -> {
				sound(level, guest, WoodlandSounds.CHESTNUT, 0.3F, pitch);
				crumbs(level, hands, new ItemStackTemplate(Items.COCOA_BEANS), 2);
			}
			case RINGLET -> {
				sound(level, guest, SoundEvents.WOOD_HIT, 0.7F, pitch);
				level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()), hands.x, hands.y, hands.z, 8, 0.15, 0.1, 0.15, 0.05);
			}
			case LONGREED -> level.sendParticles(ParticleTypes.FISHING, guest.getX(), guest.getY() + 0.1, guest.getZ(), 5, 0.4, 0.0, 0.4, 0.02);
			case FROND -> {
				sound(level, guest, SoundEvents.BONE_MEAL_USE, 0.25F, pitch);
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER, hands.x, hands.y - 0.5, hands.z, 4, 0.4, 0.2, 0.4, 0.0);
			}
			case KETTLE -> {
				sound(level, guest, SoundEvents.CAMPFIRE_CRACKLE, 0.8F, pitch);
				level.sendParticles(ParticleTypes.WHITE_SMOKE, guest.getX(), guest.getY() + 1.4, guest.getZ(), 4, 0.1, 0.1, 0.1, 0.01);
			}
			case NIGHTPOST -> {
				sound(level, guest, WoodlandSounds.PAGE, 0.3F, 1.3F);
				level.sendParticles(ParticleTypes.WAX_OFF, hands.x, hands.y, hands.z, 3, 0.4, 0.4, 0.4, 0.2);
			}
			case PATTER -> {
				sound(level, guest, WoodlandSounds.RAIN_DRUM, 0.35F, 0.8F + 0.1F * random.nextInt(5));
				level.sendParticles(ParticleTypes.NOTE, guest.getX(), guest.getEyeY() + 0.7, guest.getZ(), 1, 0.2, 0.1, 0.2, 1.0);
			}
			case HARMONY -> guest.hum(0.35F);
		}
	}

	private static void sound(final ServerLevel level, final GuestEntity guest, final SoundEvent sound, final float volume, final float pitch) {
		level.playSound(null, guest.getX(), guest.getY(), guest.getZ(), sound, SoundSource.NEUTRAL, volume, pitch);
	}

	private static void crumbs(final ServerLevel level, final Vec3 at, final ItemStackTemplate of, final int many) {
		level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, of), at.x, at.y, at.z, many, 0.1, 0.1, 0.1, 0.02);
	}
}
