package life.shizune.woodland.client;

import life.shizune.woodland.guest.ValleyFolk;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * On some clear nights, very late, a bell far out over the sea rings three times, slowly, and stops. Nothing says
 * whose it is. Patter, who keeps time with everything, does not keep time with this. On the first night the lighthouse
 * out there is lit again, it rings early in the evening, as if answering the valley's own bell.
 */
public final class FarBell {
	/** One night in seven, at this hour, three strokes this many ticks apart. */
	private static final int NIGHTS = 7;
	private static final double HOUR = 23.5;
	private static final int APART = 60;
	private static final int STROKES = 3;
	private static final double HEARD = 16.0;
	/** The first night the lighthouse is lit, it rings early, once, as if in answer; this mark says it has. */
	private static final double ANSWER = 20.5;
	public static final String ANSWERED = "farbell";

	/** The night it last rang, and how far through its strokes it is. */
	private static int rang = -1;
	private static int left;
	private static int wait;

	private FarBell() {
	}

	static void tick(final Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			return;
		}
		if (left > 0) {
			if (--wait <= 0) {
				strike(mc);
				left--;
				wait = APART;
			}
			return;
		}
		int day = Almanac.day(mc.level);
		double hour = Almanac.hour(mc.level);
		if (day != rang && tonight(day) && hour >= HOUR && hour < HOUR + 0.5 && !mc.level.isRaining()) {
			start(mc, day);
		} else if (day != rang && FarLight.lit(mc) && hour >= ANSWER && hour < ANSWER + 1.0 && !Valley.of(mc.player).has(ANSWERED)) {
			// the first night the lighthouse is lit again, early in the evening, the far bell answers the valley's
			ClientPlayNetworking.send(new Ask("farbell", "", 1));
			start(mc, day);
			Notices.add(Component.translatable("notice.woodland.farbell"));
		}
	}

	/** Whether this is one of the nights it rings: the same nights for everybody in the valley. */
	public static boolean tonight(final int day) {
		return RandomSource.create(day * 7919L + 31L).nextInt(NIGHTS) == 0;
	}

	/** Rings it now, for the game test as on the night. */
	public static void start(final Minecraft mc, final int day) {
		rang = day;
		left = STROKES;
		wait = 1;
		// Patter stops, and lets it go by
		for (ValleyFolk folk : mc.level.getEntitiesOfClass(ValleyFolk.class, mc.player.getBoundingBox().inflate(HEARD), f -> f.id().equals("patter") && !f.dozing())) {
			Greetings.say(folk.getId(), "", Component.translatable("greet.woodland.patter.three"), STROKES * APART + 20, -1);
			break;
		}
	}

	private static void strike(final Minecraft mc) {
		// far away and low, from no one place: a sound across water
		mc.getSoundManager().play(new SimpleSoundInstance(WoodlandSounds.BELL.location(), SoundSource.AMBIENT, 0.18F, 0.5F,
			SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true));
	}

	/** Whether it is ringing now. */
	public static boolean ringing() {
		return left > 0;
	}

	/** On leaving a world. */
	static void clear() {
		rang = -1;
		left = 0;
	}
}
