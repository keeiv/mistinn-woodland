package life.shizune.woodland.world;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Where the bell can no longer be heard. Whoever walks on into the fog there walks out of it again at the place they
 * went in, facing home. On foot, in a boat or through the air, it makes no difference.
 */
public final class FogEdge {
	/** How far into the fog a person gets before it turns them round. */
	private static final double DEPTH = 5.0;

	/** The last place each person stood where the bell is heard. */
	private static final Map<UUID, Vec3> LAST_HEARD = new HashMap<>();

	private FogEdge() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 4 == 0) {
				server.getPlayerList().getPlayers().forEach(FogEdge::watch);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> LAST_HEARD.remove(handler.player.getUUID()));
	}

	private static void watch(final ServerPlayer player) {
		ServerLevel level = player.level();
		if (level.dimension() != Level.OVERWORLD || player.isSpectator() || player.isCreative()) {
			return;
		}
		double outside = Zone.outside(player.getX(), player.getZ(), Valley.parts(Valley.of(level)));
		if (outside < 0.0) {
			LAST_HEARD.put(player.getUUID(), player.position());
		} else if (outside > DEPTH) {
			turnRound(player);
		}
	}

	private static void turnRound(final ServerPlayer player) {
		Vec3 back = LAST_HEARD.getOrDefault(player.getUUID(), Vec3.atBottomCenterOf(Places.ARRIVAL));
		if (Zone.outside(back.x, back.z, Valley.parts(Valley.of(player.level()))) > 0.0) {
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
