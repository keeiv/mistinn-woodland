package life.shizune.woodland.client;

import java.util.function.Function;
import life.shizune.woodland.guest.Happenings;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.time.Season;
import life.shizune.woodland.time.Turning;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** What is in the air: petals in spring, fireflies on summer nights, leaves in autumn, a few flakes in winter, and more off every tree on a windy day. */
final class Drift {
	private static final int REACH = 14;
	private static final int TRIES = 36;
	private static final int WINDY = 3;

	private Drift() {
	}

	static void tick(final ClientLevel level, final Player player) {
		Season season = Turning.now();
		if (season == null || !Valley.of(level).has(Valley.RUNG)) {
			return;
		}
		RandomSource random = level.getRandom();
		// on a windy day every tree lets go of more, whatever the season
		if (Happenings.today(level) == Happenings.Kind.WINDY) {
			for (int i = 0; i < WINDY; i++) {
				fall(level, player, random, 1, pos -> season == Season.SPRING ? ParticleTypes.CHERRY_LEAVES
					: ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, season == Season.AUTUMN ? Colours.autumn(pos) : BiomeColors.getAverageFoliageColor(level, pos)));
			}
		}
		switch (season) {
			case SPRING -> fall(level, player, random, 3, pos -> ParticleTypes.CHERRY_LEAVES);
			case SUMMER -> {
				if (Almanac.night(Almanac.hour(level)) && !level.isRaining()) {
					glow(level, player, random);
				}
			}
			case AUTUMN -> fall(level, player, random, 1, pos -> ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, Colours.autumn(pos)));
			case WINTER -> {
				if (random.nextInt(2) == 0) {
					BlockPos pos = near(player, random, 10);
					if (level.canSeeSky(pos)) {
						level.addParticle(ParticleTypes.SNOWFLAKE, pos.getX() + random.nextDouble(), pos.getY() + 2.0, pos.getZ() + random.nextDouble(), 0.0, -0.05, 0.0);
					}
				}
			}
		}
	}

	private static BlockPos near(final Player player, final RandomSource random, final int up) {
		return player.blockPosition().offset(random.nextInt(REACH * 2 + 1) - REACH, random.nextInt(up + 1), random.nextInt(REACH * 2 + 1) - REACH);
	}

	/** Looks for leaves with air under them, and lets one go. */
	private static void fall(final ClientLevel level, final Player player, final RandomSource random, final int seldom, final Function<BlockPos, ParticleOptions> what) {
		if (random.nextInt(seldom) != 0) {
			return;
		}
		for (int i = 0; i < TRIES; i++) {
			BlockPos pos = near(player, random, 12);
			if (level.getBlockState(pos).is(BlockTags.LEAVES) && !level.getBlockState(pos).is(Blocks.SPRUCE_LEAVES) && level.getBlockState(pos.below()).isAir()) {
				level.addParticle(what.apply(pos), pos.getX() + random.nextDouble(), pos.getY() - 0.05, pos.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
				return;
			}
		}
	}

	private static void glow(final ClientLevel level, final Player player, final RandomSource random) {
		BlockPos pos = near(player, random, 0);
		BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
		if (Math.abs(ground.getY() - player.getY()) < 8.0) {
			level.addParticle(ParticleTypes.FIREFLY, pos.getX() + random.nextDouble(), ground.getY() + 0.4 + random.nextDouble() * 2.0, pos.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
		}
	}
}
