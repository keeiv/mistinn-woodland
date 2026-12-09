package life.shizune.woodland.client.screen;

import java.util.Map;
import java.util.Set;
import life.shizune.woodland.Woodland;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.Nullable;

/**
 * How each guest sounds while their words are written out: not words, a small note now and then, on an instrument and
 * at a height that is theirs. The snail is slow and low on the flute, the salamander quick and high, the heron says
 * little and that on the didgeridoo. Somebody passing through sounds plain.
 */
public final class Voices {
	/** One voice: the instrument, how high, how loud, and every how many letters it sounds. */
	public record Voice(Holder<SoundEvent> sound, float pitch, float volume, int every) {
	}

	private static final Voice PLAIN = new Voice(SoundEvents.NOTE_BLOCK_HARP, 1.0F, 0.16F, 3);
	private static final Map<String, Voice> GUESTS = Map.ofEntries(
		Map.entry("whorl", new Voice(SoundEvents.NOTE_BLOCK_FLUTE, 0.84F, 0.16F, 4)),
		Map.entry("burr", new Voice(SoundEvents.NOTE_BLOCK_BASS, 0.9F, 0.3F, 3)),
		Map.entry("ringlet", new Voice(SoundEvents.NOTE_BLOCK_BANJO, 1.2F, 0.18F, 3)),
		Map.entry("longreed", new Voice(SoundEvents.NOTE_BLOCK_DIDGERIDOO, 0.94F, 0.2F, 4)),
		Map.entry("frond", new Voice(SoundEvents.NOTE_BLOCK_CHIME, 1.26F, 0.1F, 3)),
		Map.entry("kettle", new Voice(SoundEvents.NOTE_BLOCK_BIT, 1.5F, 0.12F, 2)),
		Map.entry("nightpost", new Voice(SoundEvents.NOTE_BLOCK_XYLOPHONE, 1.06F, 0.16F, 3)),
		Map.entry("patter", new Voice(SoundEvents.NOTE_BLOCK_PLING, 1.12F, 0.14F, 2)),
		Map.entry("harmony", new Voice(SoundEvents.NOTE_BLOCK_HARP, 0.8F, 0.16F, 3)),
		// the callers who pass through: a road guitar, a soft high harp, a small clear bar, a wooden click
		Map.entry("pocket", new Voice(SoundEvents.NOTE_BLOCK_GUITAR, 1.0F, 0.16F, 3)),
		Map.entry("skein", new Voice(SoundEvents.NOTE_BLOCK_HARP, 1.35F, 0.12F, 3)),
		Map.entry("tally", new Voice(SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE, 1.3F, 0.12F, 3)),
		Map.entry("drawer", new Voice(SoundEvents.NOTE_BLOCK_HAT, 0.7F, 0.22F, 3)));
	/** The guests who have been drawn, whose picture stands by their words. */
	private static final Set<String> DRAWN = Set.of("whorl", "burr", "ringlet", "longreed", "frond", "kettle", "nightpost", "patter", "harmony");

	/** The note sounding now, to be stopped by the next. */
	private static @Nullable SoundInstance last;
	/** The fewest ticks between two notes: never more than ten a second. */
	static final int GAP = 2;

	private Voices() {
	}

	public static Voice of(final String who) {
		return GUESTS.getOrDefault(who, PLAIN);
	}

	/** The guest's picture, if there is one. */
	public static @Nullable Identifier picture(final String who) {
		return DRAWN.contains(who) ? Woodland.id("textures/gui/title/guest_" + who + ".png") : null;
	}

	/** Whether a letter is said at all: a space or a mark is not. */
	static boolean said(final char c) {
		return Character.isLetterOrDigit(c);
	}

	/** How many ticks the writing waits after a letter: a beat after a full stop, a little after a comma. */
	static int rest(final char c) {
		return switch (c) {
			case '。', '！', '？', '!', '?', '.', '…', '」', '"' -> 3;
			case '，', '、', ',', '—', ';', '；', '：', ':' -> 2;
			default -> 0;
		};
	}

	/**
	 * Sounds one letter, a little higher or lower by which letter it is, so a line has a tune of its own. The note before
	 * is stopped as this one starts: each is short and clear, and their tails never pile up into a hum.
	 */
	public static void say(final Voice voice, final char c) {
		float wobble = 0.9F + (c * 7 % 11) * 0.02F;
		SoundManager sounds = Minecraft.getInstance().getSoundManager();
		if (last != null) {
			sounds.stop(last);
		}
		last = SimpleSoundInstance.forUI(voice.sound().value(), voice.pitch() * wobble, voice.volume());
		sounds.play(last);
	}
}
