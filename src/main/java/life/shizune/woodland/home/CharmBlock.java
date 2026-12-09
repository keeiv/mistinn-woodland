package life.shizune.woodland.home;

import java.util.Locale;
import life.shizune.woodland.guest.Music;
import life.shizune.woodland.guest.Piece;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.time.Almanac;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Something that does one small thing when it is touched, and has no other use. */
public final class CharmBlock extends HomeBlock {
	/** How many pictures there are to find in the stars. */
	private static final int STARS = 6;

	/** The small things. */
	public enum Charm {
		/** Tells the hour. */
		CLOCK,
		/** Plays the keeper's tune. */
		TUNE,
		/** Sounds like rain. */
		DRUM,
		/** Looks at the sky. */
		STARS,
		/** Plays the valley's music in the cottage. */
		SHELL,
		/** A note out of reeds. */
		ORGAN,
		/** A note off a string. */
		CELLO
	}

	private final Charm charm;

	public CharmBlock(final Properties properties, final int width, final int height, final Charm charm) {
		super(properties, width, height);
		this.charm = charm;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (level instanceof ServerLevel server) {
			switch (this.charm) {
				case CLOCK -> {
					server.playSound(null, pos, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.4F, 1.4F);
					player.sendOverlayMessage(Component.translatable("message.woodland.clock", Almanac.written(level)));
				}
				case TUNE -> {
					server.playSound(null, pos, WoodlandSounds.MUSIC_BOX, SoundSource.RECORDS, 0.8F, 1.0F);
					note(server, pos);
				}
				case DRUM -> server.playSound(null, pos, WoodlandSounds.RAIN_DRUM, SoundSource.RECORDS, 0.9F, 0.85F + 0.05F * server.getRandom().nextInt(7));
				case SHELL -> {
					if (player instanceof ServerPlayer listener) {
						Piece.turn(listener);
						server.playSound(null, pos, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.3F, 0.8F);
						note(server, pos);
					}
				}
				case ORGAN -> {
					int at = server.getRandom().nextInt(Music.PITCHES.length);
					server.playSound(null, pos, WoodlandSounds.FLUTE, SoundSource.RECORDS, 0.7F, Music.PITCHES[at] * 0.75F);
					server.playSound(null, pos, WoodlandSounds.FLUTE, SoundSource.RECORDS, 0.5F, Music.PITCHES[(at + 2) % Music.PITCHES.length] * 0.75F);
					note(server, pos);
				}
				case CELLO -> {
					server.playSound(null, pos, WoodlandSounds.HUM, SoundSource.RECORDS, 0.9F, Music.PITCHES[server.getRandom().nextInt(Music.PITCHES.length)] * 0.6F);
					note(server, pos);
				}
				case STARS -> player.sendOverlayMessage(Component.translatable("message.woodland.stars." + sky(level)));
			}
		}
		return InteractionResult.SUCCESS;
	}

	private static void note(final ServerLevel level, final BlockPos pos) {
		level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 1, 0.0, 0.0, 0.0, 0.4);
	}

	/** What there is to see: nothing by day or in rain, else one of the pictures, the same for a whole night. */
	private static String sky(final Level level) {
		if (!Almanac.night(Almanac.hour(level))) {
			return "day";
		}
		return level.isRaining() ? "rain" : String.format(Locale.ROOT, "%d", Math.floorMod(Almanac.day(level), STARS) + 1);
	}
}
