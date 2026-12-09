package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Gestures go round to everybody who can see them, and whoever lives here answers in kind. */
public final class Gestures {
	private static final double SEEN = 8.0;
	private static final int REST = 8;
	private static final int LINES = 2;
	private static final Map<UUID, Integer> LAST = new HashMap<>();
	private static final List<Reply> REPLIES = new ArrayList<>();

	/** An answer on its way. */
	private record Reply(int at, ValleyFolk who, ServerPlayer to, Gesture gesture) {
	}

	private Gestures() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			LAST.clear();
			REPLIES.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			List<Reply> due = REPLIES.stream().filter(r -> r.at <= server.getTickCount()).toList();
			REPLIES.removeAll(due);
			due.forEach(Gestures::answer);
		});
	}

	/** Somebody makes a gesture. */
	public static void made(final ServerPlayer player, final String id) {
		Gesture gesture = Gesture.byId(id);
		int now = player.level().getServer().getTickCount();
		if (gesture == null || player.isSpectator() || now - LAST.getOrDefault(player.getUUID(), -REST) < REST) {
			return;
		}
		LAST.put(player.getUUID(), now);
		show(player, gesture);
		Valley.change(player, l -> l.with("gesture/" + id));
		REPLIES.removeIf(r -> r.to == player);
		for (ValleyFolk folk : player.level().getEntitiesOfClass(ValleyFolk.class, player.getBoundingBox().inflate(SEEN), f -> !f.dozing() && f.hasLineOfSight(player))) {
			folk.listen(player);
			REPLIES.add(new Reply(now + 14 + player.getRandom().nextInt(16), folk, player, gesture));
		}
	}

	private static void answer(final Reply reply) {
		if (reply.who.isRemoved() || reply.to.isRemoved() || reply.who.level() != reply.to.level()) {
			return;
		}
		show(reply.who, reply.gesture.answer());
		reply.who.hum(0.5F);
		int today = Almanac.day(reply.to.level()) + 1;
		String key = "gestured/" + reply.who.id();
		if (Valley.of(reply.to).count(key) != today) {
			Valley.change(reply.to, l -> l.with(key, today));
			if (reply.who instanceof GuestEntity guest) {
				Errands.befriend(reply.to, guest.kind(), 1);
			}
			int which = 1 + reply.to.getRandom().nextInt(LINES);
			reply.to.sendSystemMessage(Component.translatable("gesture.woodland." + reply.gesture.id() + "." + which, reply.who.getName()), true);
		}
	}

	private static void show(final Entity who, final Gesture gesture) {
		List<ServerPlayer> eyes = new ArrayList<>(PlayerLookup.tracking(who));
		if (who instanceof ServerPlayer player && !eyes.contains(player)) {
			eyes.add(player);
		}
		eyes.forEach(p -> Show.to(p, Show.GESTURE, gesture.id(), List.of(), String.valueOf(who.getId())));
	}
}
