package life.shizune.woodland.nature;

import java.util.ArrayList;
import java.util.List;
import life.shizune.woodland.guest.Caller;
import life.shizune.woodland.guest.Work;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Isle;
import life.shizune.woodland.world.IsleKind;
import life.shizune.woodland.world.Isles;
import life.shizune.woodland.world.Works;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** On clear nights now and then a star comes down near somebody, and a splinter of it lies in the grass. */
public final class Stars {
	private static final int FALL = 26;
	/** Seconds between two, more or less. */
	private static final int EVERY = 45;
	private static final int MOST = 4;
	private static final List<Falling> FALLING = new ArrayList<>();

	/** One on its way down. */
	private static final class Falling {
		private final ServerLevel level;
		private final Vec3 from;
		private final Vec3 to;
		private int age;

		private Falling(final ServerLevel level, final Vec3 from, final Vec3 to) {
			this.level = level;
			this.from = from;
			this.to = to;
		}

		/** A little further; true once it has landed. */
		private boolean fall() {
			this.age++;
			for (double part = 0.0; part < 1.0; part += 0.25) {
				Vec3 at = this.from.lerp(this.to, (this.age - part) / FALL);
				this.level.sendParticles(ParticleTypes.END_ROD, true, true, at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0.0);
			}
			if (this.age < FALL) {
				return false;
			}
			this.level.addFreshEntity(WildEntity.material(this.level, new ItemStack(WoodlandItems.STAR_SHARD), this.to));
			this.level.playSound(null, BlockPos.containing(this.to), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 1.6F, 1.5F);
			return true;
		}
	}

	private Stars() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> FALLING.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			FALLING.removeIf(Falling::fall);
			if (server.getTickCount() % 20 == 0 && clear(server.overworld())) {
				// the one who counts them seems to bring them down
				int every = Caller.here(Valley.of(server)) == Caller.TALLY || Caller.TALLY.settled(Valley.of(server)) ? EVERY / 2 : EVERY;
				boolean tower = Work.LOOKOUT.built(Valley.of(server));
				for (ServerPlayer player : server.getPlayerList().getPlayers()) {
					boolean high = Isles.here(player.level()) ? Isle.at(player.getX()).kind() == IsleKind.STAR : tower && player.blockPosition().closerThan(Works.TOP, 12.0);
					if (player.getRandom().nextInt(high ? every / 2 : every) == 0) {
						drop(player);
					}
				}
			}
		});
	}

	/** Whether the stars are out. */
	private static boolean clear(final ServerLevel level) {
		return Valley.of(level).has(Valley.RUNG) && Almanac.night(Almanac.hour(level)) && !level.isRaining();
	}

	/** Brings one down somewhere near, unless a few already lie about; says whether it did. */
	public static boolean drop(final ServerPlayer player) {
		ServerLevel level = player.level();
		if (level.dimension() != Level.OVERWORLD && !Isles.here(level) || player.isSpectator()
			|| level.getEntitiesOfClass(WildEntity.class, player.getBoundingBox().inflate(48.0), w -> w.item().is(WoodlandItems.STAR_SHARD)).size() >= MOST) {
			return false;
		}
		Vec3 spot = Nature.spot(level, player, 6.0, 20.0);
		if (spot == null || !level.getFluidState(BlockPos.containing(spot.x, spot.y - 0.5, spot.z)).isEmpty()) {
			return false;
		}
		double turn = player.getRandom().nextDouble() * Mth.TWO_PI;
		FALLING.add(new Falling(level, spot.add(Math.cos(turn) * 22.0, 34.0, Math.sin(turn) * 22.0), spot));
		return true;
	}
}
