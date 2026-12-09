package life.shizune.woodland.guest;

import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Places;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** The bell's own tune: eight notes somebody wrote for it, played softly at morning, noon and evening, or every hour by the wall clock. */
public final class BellTune {
	public static final int LENGTH = 8;
	/** Nothing is struck on this beat. */
	public static final char REST = '-';
	public static final String NONE = "--------";
	private static final String KEY = "belltune";
	private static final int BEAT = 7;
	/** The bell's voice for a tune is a small one. */
	public static final float HIGH = 1.3F;
	private static String playing = "";
	private static int tick;
	private static int hour = -1;

	private BellTune() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			playing = "";
			hour = -1;
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (!playing.isEmpty()) {
				step(server.overworld());
			}
			int now = (int) Almanac.hour(server.overworld());
			if (now != hour) {
				boolean on = hour >= 0 && (Valley.of(server).has(Valley.OWN_CLOCK) ? now >= 7 && now <= 21 : now == 7 || now == 12 || now == 18);
				hour = now;
				if (on && Valley.of(server).has(Valley.RUNG)) {
					play(of(Valley.of(server)));
				}
			}
		});
	}

	private static void step(final ServerLevel level) {
		if (tick++ % BEAT != 0) {
			return;
		}
		int at = (tick - 1) / BEAT;
		if (at >= playing.length()) {
			playing = "";
			return;
		}
		if (playing.charAt(at) != REST) {
			level.playSound(null, Places.BELL, WoodlandSounds.BELL, SoundSource.BLOCKS, 2.5F, Music.PITCHES[playing.charAt(at) - '0'] * HIGH);
			level.sendParticles(ParticleTypes.NOTE, Places.BELL.getX() + 0.5, Places.BELL.getY() - 0.2, Places.BELL.getZ() + 0.5, 0, (playing.charAt(at) - '0') / 5.0, 0.0, 0.0, 1.0);
		}
	}

	private static void play(final String tune) {
		if (!tune.equals(NONE)) {
			playing = tune;
			tick = 0;
		}
	}

	/** Whether it is in the middle of it. */
	public static boolean sings() {
		return !playing.isEmpty();
	}

	/** The tune it has now. */
	public static String of(final Ledger valley) {
		StringBuilder tune = new StringBuilder();
		int left = valley.count(KEY);
		for (int i = 0; i < LENGTH; i++) {
			tune.append(left % 6 == 0 ? REST : (char) ('0' + left % 6 - 1));
			left /= 6;
		}
		return tune.toString();
	}

	/** Somebody gives the bell another. */
	static void write(final ServerPlayer player, final String tune) {
		if (tune.length() != LENGTH || !tune.chars().allMatch(c -> c == REST || c >= '0' && c <= '4') || !player.isHolding(WoodlandItems.BELL_SCORE)
			|| player.blockPosition().distSqr(Places.BELL) > 100.0) {
			return;
		}
		int code = 0;
		for (int i = LENGTH - 1; i >= 0; i--) {
			code = code * 6 + (tune.charAt(i) == REST ? 0 : tune.charAt(i) - '0' + 1);
		}
		int kept = code;
		Valley.change(player.level().getServer(), l -> l.with(KEY, kept));
		if (!tune.equals(NONE)) {
			Valley.change(player, l -> l.with("belltune", 1));
			player.level().getServer().getPlayerList().getPlayers().forEach(p -> p.sendSystemMessage(Component.translatable("message.woodland.belltune", player.getDisplayName()), true));
		}
		play(tune);
	}
}
