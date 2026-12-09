package life.shizune.woodland.client;

import java.util.HashMap;
import java.util.Map;
import life.shizune.woodland.client.screen.Voices;
import life.shizune.woodland.guest.Caller;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.ValleyFolk;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.time.Season;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Guests, and those passing through, say something small over their heads when somebody comes near: good morning at the right hour, or whatever is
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
	/** Whom the speaker turns to: another entity, or the player when it is none. */
	private static int towards = -1;
	private static @Nullable Component words;
	private static int left;
	private static int shown = SHOWN;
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
			int said = shown - left;
			// words said with no voice (an empty one) sound no notes
			if (!voice.isEmpty() && said % 4 == 1 && said / 4 < NOTES && words != null) {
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
		if (Asides.tick(mc)) {
			return;
		}
		for (ValleyFolk folk : mc.level.getEntitiesOfClass(ValleyFolk.class, mc.player.getBoundingBox().inflate(NEAR))) {
			String id = folk.id();
			if (!isGuest(id) && !isCaller(id) || folk.dozing() || folk.distanceTo(mc.player) > NEAR || ticks - LAST.getOrDefault(id, -AGAIN * 2L) < AGAIN) {
				continue;
			}
			LAST.put(id, ticks);
			boolean rain = mc.level.isRaining() && Almanac.season(mc.level) != Season.WINTER;
			say(folk.getId(), id, Component.translatable("greet.woodland." + id + "." + which(Almanac.hour(mc.level), folk.getRandom().nextInt(4), rain)), SHOWN, -1);
			return;
		}
	}

	/** The greeting for the weather when it rains, as everybody says something about the rain; else as {@link #which(double, int)}. */
	public static String which(final double hour, final int roll, final boolean rain) {
		return rain && roll < 2 ? "rain" : which(hour, roll);
	}

	/** The time of day's greeting, or now and then something else that is on their mind. */
	public static String which(final double hour, final int roll) {
		if (roll >= 2) {
			return "any_" + (roll - 1);
		}
		return hour >= 5.0 && hour < 10.0 ? "morning" : hour >= 10.0 && hour < 18.0 ? "day" : "night";
	}

	/** Puts words over somebody's head, in their voice, for so long. */
	static void say(final int entity, final String who, final Component said, final int ticksShown, final int to) {
		speaker = entity;
		towards = to;
		voice = who;
		words = said;
		shown = ticksShown;
		left = ticksShown;
	}

	/** Whether somebody has words over their head now. */
	static boolean busy() {
		return left > 0;
	}

	/** The client's own tick count, for those that wait on it. */
	static long now() {
		return ticks;
	}

	/** Whether this is somebody passing through, who greets as the guests do. */
	static boolean isCaller(final String id) {
		for (Caller caller : Caller.values()) {
			if (caller.id().equals(id)) {
				return true;
			}
		}
		return false;
	}

	static boolean isGuest(final String id) {
		for (GuestKind kind : GuestKind.values()) {
			if (kind.id().equals(id)) {
				return true;
			}
		}
		return false;
	}

	/** Where this entity looks while it speaks: at whom it speaks to; none when it is not speaking. */
	public static @Nullable Vec3 looksAt(final int entity, final float partial) {
		Minecraft mc = Minecraft.getInstance();
		if (entity != speaker || mc.level == null || mc.player == null) {
			return null;
		}
		Entity to = towards < 0 ? mc.player : mc.level.getEntity(towards);
		return to == null ? null : to.getEyePosition(partial);
	}

	/** How far the speaker's head has turned, 0 to 1: round over the first few ticks, and back over the last. */
	public static float turned(final float partial) {
		float said = shown - left + partial;
		float t = Mth.clamp(Math.min(said, left - partial) / 6.0F, 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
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
		Asides.clear();
	}
}
