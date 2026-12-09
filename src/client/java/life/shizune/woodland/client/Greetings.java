package life.shizune.woodland.client;

import java.util.HashMap;
import java.util.Map;
import life.shizune.woodland.client.screen.Voices;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.ValleyFolk;
import life.shizune.woodland.time.Almanac;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Guests say something small over their heads when somebody comes near: good morning at the right hour, or whatever is
 * on their mind, in their own voice. Not every time: each waits a while before it greets again, and only one speaks
 * at once, so that the valley is friendly and not loud.
 */
public final class Greetings {
	/** How near one has to come. */
	private static final double NEAR = 6.0;
	/** How long the words stay over the head. */
	static final int SHOWN = 70;
	/** How long before the same guest greets again: two minutes. */
	private static final int AGAIN = 2400;
	/** The voice sounds this many times, a few ticks apart. */
	private static final int NOTES = 3;

	/** The entity speaking now, what it says, and for how long yet. */
	private static int speaker = -1;
	private static @Nullable Component words;
	private static int left;
	private static String voice = "";
	/** When each guest last greeted, by the client's own tick count. */
	private static final Map<String, Long> LAST = new HashMap<>();
	private static long ticks;

	private Greetings() {
	}

	static void tick(final Minecraft mc) {
		ticks++;
		if (left > 0) {
			left--;
			int said = SHOWN - left;
			if (said % 4 == 1 && said / 4 < NOTES && words != null) {
				Voices.say(Voices.of(voice), words.getString().charAt(Math.min(said, words.getString().length() - 1)));
			}
			if (left == 0) {
				speaker = -1;
				words = null;
			}
			return;
		}
		if (mc.player == null || mc.level == null || mc.gui.screen() != null) {
			return;
		}
		for (ValleyFolk folk : mc.level.getEntitiesOfClass(ValleyFolk.class, mc.player.getBoundingBox().inflate(NEAR))) {
			String id = folk.id();
			if (!isGuest(id) || folk.dozing() || folk.distanceTo(mc.player) > NEAR || ticks - LAST.getOrDefault(id, -AGAIN * 2L) < AGAIN) {
				continue;
			}
			LAST.put(id, ticks);
			speaker = folk.getId();
			voice = id;
			words = Component.translatable("greet.woodland." + id + "." + which(Almanac.hour(mc.level), folk.getRandom().nextInt(4)));
			left = SHOWN;
			return;
		}
	}

	/** The time of day's greeting, or now and then something else that is on their mind. */
	public static String which(final double hour, final int roll) {
		if (roll >= 2) {
			return "any_" + (roll - 1);
		}
		return hour >= 5.0 && hour < 10.0 ? "morning" : hour >= 10.0 && hour < 18.0 ? "day" : "night";
	}

	private static boolean isGuest(final String id) {
		for (GuestKind kind : GuestKind.values()) {
			if (kind.id().equals(id)) {
				return true;
			}
		}
		return false;
	}

	/** What this entity is saying over its head now, if anything. */
	public static @Nullable Component over(final int entity) {
		return entity == speaker ? words : null;
	}

	/** On leaving a world, and for tests: nobody is mid-greeting, and everybody may greet again. */
	public static void clear() {
		speaker = -1;
		words = null;
		left = 0;
		LAST.clear();
	}
}
