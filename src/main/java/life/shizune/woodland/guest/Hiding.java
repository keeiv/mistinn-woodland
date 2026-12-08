package life.shizune.woodland.guest;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.ValleyShape;
import life.shizune.woodland.world.Zone;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Hide and seek. Whoever hides hums its note now and then, and comes out by itself before anybody could tire of it. */
final class Hiding {
	private static final int COUNT = 60;
	private static final int PATIENCE = 20 * 60 * 3;
	private static final int REWARD = 45;

	/** Somebody hidden: who is looking, where it went, when the count is over and when it gives up. */
	private record Game(UUID seeker, BlockPos at, int from, int until) {
	}

	private static final Map<GuestKind, Game> GAMES = new EnumMap<>(GuestKind.class);

	private Hiding() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> GAMES.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (GuestKind kind : List.copyOf(GAMES.keySet())) {
				tick(server, kind, GAMES.get(kind));
			}
		});
	}

	/** Nobody is asked to look for anybody in the dark. */
	static boolean light(final ServerLevel level) {
		double hour = Almanac.hour(level);
		return hour >= 6.5 && hour < 17.0;
	}

	/** Where it has hidden, if it has. */
	static @Nullable BlockPos at(final GuestKind kind) {
		Game game = GAMES.get(kind);
		return game == null ? null : game.at;
	}

	static void start(final ServerPlayer player, final GuestEntity guest) {
		if (Wishes.open(Valley.of(player), guest.kind()) != Wish.HIDE || GAMES.containsKey(guest.kind())) {
			return;
		}
		if (!light(player.level())) {
			Errands.say(player, guest, List.of(Component.translatable("talk.woodland.want.dark")));
			return;
		}
		int now = player.level().getServer().getTickCount();
		GAMES.put(guest.kind(), new Game(player.getUUID(), away(player, guest), now + COUNT, now + COUNT + PATIENCE));
		player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, COUNT + 10, 0, false, false, false));
		player.sendSystemMessage(Component.translatable("message.woodland.hide.count"), true);
	}

	/** A dry spot some way off that cannot be seen from here, or failing that any. */
	private static BlockPos away(final ServerPlayer player, final GuestEntity guest) {
		ServerLevel level = player.level();
		BlockPos any = guest.blockPosition();
		for (int tries = 0; tries < 120; tries++) {
			double turn = player.getRandom().nextDouble() * Mth.TWO_PI;
			double far = 10.0 + player.getRandom().nextDouble() * 16.0;
			int x = Mth.floor(guest.getX() + Math.cos(turn) * far);
			int z = Mth.floor(guest.getZ() + Math.sin(turn) * far);
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			BlockPos at = new BlockPos(x, y, z);
			if (Zone.outside(x, z, Valley.parts(Valley.of(level))) > -3.0 || y != ValleyShape.ground(x, z) + 1 || !level.getFluidState(at.below()).isEmpty() || Math.abs(y - guest.getY()) > 6.0) {
				continue;
			}
			any = at;
			Vec3 head = Vec3.atCenterOf(at).add(0.0, 0.6, 0.0);
			if (level.clip(new ClipContext(player.getEyePosition(), head, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) {
				return at;
			}
		}
		return any;
	}

	private static void tick(final MinecraftServer server, final GuestKind kind, final Game game) {
		GuestEntity guest = Rounds.find(kind);
		int now = server.getTickCount();
		if (now >= game.until) {
			GAMES.remove(kind);
			ServerPlayer seeker = server.getPlayerList().getPlayer(game.seeker);
			if (seeker != null) {
				seeker.sendSystemMessage(Component.translatable("message.woodland.hide.out", Component.translatable("guest.woodland." + kind.id())), true);
			}
		} else if (guest != null && now == game.from) {
			guest.hide(game.at);
			ServerPlayer seeker = server.getPlayerList().getPlayer(game.seeker);
			if (seeker != null) {
				seeker.sendSystemMessage(Component.translatable("message.woodland.hide.seek"), true);
			}
		} else if (guest != null && now > game.from + 100 && now % 120 == 0) {
			guest.hum(0.9F);
			server.overworld().sendParticles(ParticleTypes.NOTE, guest.getX(), guest.getEyeY() + 0.7, guest.getZ(), 1, 0.2, 0.1, 0.2, 1.0);
		}
	}

	/** Somebody has come upon it. */
	static boolean found(final ServerPlayer player, final GuestEntity guest) {
		Game game = GAMES.get(guest.kind());
		if (game == null || player.level().getServer().getTickCount() <= game.from) {
			return false;
		}
		GAMES.remove(guest.kind());
		guest.hum(1.2F);
		String line = "talk.woodland." + guest.kind().id() + ".hidden";
		if (Wishes.open(Valley.of(player), guest.kind()) == Wish.HIDE) {
			Wishes.thank(player, guest, line, REWARD);
		} else {
			// somebody else was looking, and may ask for another game
			Errands.befriend(player, guest.kind(), 1);
			Errands.say(player, guest, List.of(Component.translatable(line, 0)));
		}
		return true;
	}
}
