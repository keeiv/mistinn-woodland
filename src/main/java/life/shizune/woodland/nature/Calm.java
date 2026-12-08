package life.shizune.woodland.nature;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** How quietly somebody is going about. Creeping or standing still is calm; a stride is not. */
final class Calm {
	/** Blocks a tick: faster than creeping, slower than walking. */
	private static final double STRIDE = 0.12;

	private static final Map<ServerPlayer, Calm> ALL = new WeakHashMap<>();

	private Vec3 last = Vec3.ZERO;
	private int ticks;
	private double speed;

	private Calm() {
	}

	/** Called once a tick for everybody in the valley. */
	static void watch(final ServerPlayer player) {
		Calm calm = ALL.computeIfAbsent(player, p -> new Calm());
		// the last steps fade, so one quick step is noticed for a moment and then forgotten
		calm.speed = Math.max(calm.speed * 0.8, player.position().subtract(calm.last).horizontalDistance());
		calm.last = player.position();
		calm.ticks = calm.speed < STRIDE ? calm.ticks + 1 : 0;
	}

	/** How many ticks somebody has been calm. */
	static int ticks(final ServerPlayer player) {
		Calm calm = ALL.get(player);
		return calm == null ? 0 : calm.ticks;
	}
}
