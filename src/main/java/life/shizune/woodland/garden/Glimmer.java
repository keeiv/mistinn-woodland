package life.shizune.woodland.garden;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import life.shizune.woodland.registry.Plants;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Keepsafe;
import life.shizune.woodland.world.Renewal;
import life.shizune.woodland.world.ValleyShape;
import life.shizune.woodland.world.Zone;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Once a day a patch of ground somewhere in the valley glows a little. Chestnuts planted there come up as a tree.
 * Nobody has to find it: there is another tomorrow.
 */
public final class Glimmer {
	private static final int COST = 10;
	private static final double REACH = 2.2;
	private static final int MIND = 200;
	/** When each person was last told what the patch is. */
	private static final Map<UUID, Long> TOLD = new HashMap<>();

	private Glimmer() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerLevel level = server.overworld();
			if (server.getTickCount() % 10 == 0 && !server.getPlayerList().getPlayers().isEmpty() && Renewal.valley(server) && open(level)) {
				BlockPos spot = spot(level);
				if (spot != null && level.getNearestPlayer(spot.getX(), spot.getY(), spot.getZ(), 48.0, false) != null) {
					level.sendParticles(ParticleTypes.WAX_ON, spot.getX() + 0.5, spot.getY() + 0.3, spot.getZ() + 0.5, 3, 0.35, 0.2, 0.35, 0.5);
					level.sendParticles(ParticleTypes.END_ROD, spot.getX() + 0.5, spot.getY() + 0.1, spot.getZ() + 0.5, 1, 0.3, 0.0, 0.3, 0.02);
				}
			}
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) ->
			player instanceof ServerPlayer planter && hand == InteractionHand.MAIN_HAND && touch(planter, hit.getBlockPos()) ? InteractionResult.SUCCESS : InteractionResult.PASS);
	}

	private static boolean open(final ServerLevel level) {
		Ledger valley = Valley.of(level);
		return valley.has(Valley.RUNG) && valley.count("glimmer") != Almanac.day(level) + 1;
	}

	/** Today's patch: open grass inside the bell's reach, the same for everybody; null while nobody is near it. */
	public static @Nullable BlockPos spot(final ServerLevel level) {
		Random dice = new Random(Almanac.day(level) * 104729L + 5);
		int parts = Valley.parts(Valley.of(level));
		for (int tries = 0; tries < 60; tries++) {
			Zone zone = Zone.values()[dice.nextInt(parts)];
			int x = zone.x + dice.nextInt(zone.radius * 2) - zone.radius;
			int z = zone.z + dice.nextInt(zone.radius * 2) - zone.radius;
			int y = ValleyShape.ground(x, z) + 1;
			if (zone.outside(x, z) < -6.0 && ValleyShape.surface(x, z) == y - 1 && y - 1 > ValleyShape.WATER) {
				BlockPos pos = new BlockPos(x, y, z);
				if (!level.isLoaded(pos)) {
					return null;
				}
				if (level.getBlockState(pos).canBeReplaced() && level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK) && level.getBlockState(pos.above(2)).isAir()) {
					return pos;
				}
			}
		}
		return null;
	}

	/** Somebody presses the glowing ground: the first time they are told, the second time they plant. */
	private static boolean touch(final ServerPlayer player, final BlockPos at) {
		ServerLevel level = player.level();
		if (level.dimension() != Level.OVERWORLD || !Renewal.valley(level.getServer()) || !open(level)) {
			return false;
		}
		BlockPos spot = spot(level);
		if (spot == null || Vec3.atCenterOf(at).distanceTo(Vec3.atCenterOf(spot)) > REACH) {
			return false;
		}
		if (Valley.of(player).count(Valley.CHESTNUTS) < COST) {
			player.sendOverlayMessage(Component.translatable("message.woodland.glimmer.poor"));
		} else if (level.getGameTime() - TOLD.getOrDefault(player.getUUID(), -1000L) > MIND) {
			TOLD.put(player.getUUID(), level.getGameTime());
			player.sendOverlayMessage(Component.translatable("message.woodland.glimmer"));
		} else {
			TOLD.remove(player.getUUID());
			Valley.pay(player, -COST);
			level.setBlockAndUpdate(spot, Plants.CHESTNUT_SPROUT.defaultBlockState());
			Keepsafe.mark(level, spot, true);
			Valley.change(level.getServer(), l -> l.with("glimmer", Almanac.day(level) + 1));
			Valley.change(player, l -> l.with("planted", l.count("planted") + 1));
			level.playSound(null, spot, WoodlandSounds.CHESTNUT, SoundSource.PLAYERS, 0.8F, 0.8F);
			player.sendOverlayMessage(Component.translatable("message.woodland.glimmer.planted"));
		}
		return true;
	}
}
