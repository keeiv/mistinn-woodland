package life.shizune.woodland.world;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;

/**
 * Where the map ends. Whoever walks on into the fog past the bell's reach walks out of it again at the place they went
 * in, facing home. On foot, in a boat or through the air, it makes no difference. Somebody building with everything, or
 * only watching, may go on up the slopes; the ridge behind them is the end of the world for them too.
 */
public final class FogEdge {
	/** How far past the valley's rim the ridge stands, for those the fog at the rim lets by. */
	public static final double RIDGE = 36.0;
	/** How far into the fog a person gets before it turns them round. */
	private static final double DEPTH = 5.0;
	/** The game's own border, well behind the ridge: for boats with nobody in them, and whatever else gets loose. */
	private static final double BORDER_X = 16.0;
	private static final double BORDER_Z = 1.0;
	private static final double BORDER_SIZE = 306.0;

	/** The last place each person stood where they may be. */
	private static final Map<UUID, Vec3> LAST_HEARD = new HashMap<>();

	private FogEdge() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(FogEdge::close);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 4 == 0) {
				server.getPlayerList().getPlayers().forEach(FogEdge::watch);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> LAST_HEARD.remove(handler.player.getUUID()));
	}

	/** Only a valley gets an edge: the mod may also be on a server whose world is another. */
	private static void close(final MinecraftServer server) {
		if (!(server.overworld().getChunkSource().getGenerator() instanceof ValleyGenerator)) {
			return;
		}
		WorldBorder border = server.overworld().getWorldBorder();
		border.setCenter(BORDER_X, BORDER_Z);
		border.setSize(BORDER_SIZE);
		border.setWarningBlocks(0);
		border.setWarningTime(0);
		border.setDamagePerBlock(0.0);
	}

	/** How far past the end of the map a spot lies for somebody; below zero where they may be. */
	public static double beyond(final Player player, final double x, final double z) {
		return player.isSpectator() || player.isCreative() ? Zone.outside(x, z, Zone.values().length) - RIDGE : Zone.outside(x, z, Valley.parts(Valley.of(player.level())));
	}

	private static void watch(final ServerPlayer player) {
		if (player.level().dimension() != Level.OVERWORLD) {
			return;
		}
		double beyond = beyond(player, player.getX(), player.getZ());
		if (beyond < 0.0) {
			LAST_HEARD.put(player.getUUID(), player.position());
		} else if (beyond > DEPTH) {
			turnRound(player);
		}
	}

	private static void turnRound(final ServerPlayer player) {
		Vec3 back = LAST_HEARD.getOrDefault(player.getUUID(), Vec3.atBottomCenterOf(Places.ARRIVAL));
		if (beyond(player, back.x, back.z) > 0.0) {
			back = Vec3.atBottomCenterOf(Places.ARRIVAL);
		}
		Zone zone = Zone.at(back.x, back.z);
		float home = (float) (Mth.atan2(zone.z - back.z, zone.x - back.x) * Mth.RAD_TO_DEG) - 90.0F;
		player.stopRiding();
		player.setDeltaMovement(Vec3.ZERO);
		player.connection.teleport(back.x, back.y, back.z, home, 4.0F);
		Show.to(player, Show.FOG, "", java.util.List.of());
	}

	/** The compass point a part of the valley lies in, seen from the bell: for saying where the fog has opened. */
	public static Direction towards(final Zone zone) {
		return Direction.getApproximateNearest(zone.x, 0.0, zone.z);
	}
}
