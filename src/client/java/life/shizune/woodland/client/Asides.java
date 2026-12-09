package life.shizune.woodland.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.woodland.guest.Questions;
import life.shizune.woodland.guest.ValleyFolk;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * Two guests (or a guest and somebody passing through) who stand together say something to each other now and then, when somebody is about to hear it: one
 * says a small thing to the other by name, and the other answers in its own way. Over their heads, as a greeting is,
 * and seldom, so that it is overheard rather than performed.
 */
public final class Asides {
	/** How near two guests stand to be talking, and how near one has to be to hear. */
	private static final double TOGETHER = 3.5;
	private static final double HEARD = 14.0;
	/** How long the first words stay up, the pause before the answer, and how long the answer stays. */
	static final int SAID = 80;
	private static final int PAUSE = 8;
	private static final int ANSWER = 60;
	/** How seldom: a minute between any two, five between the same two. */
	private static final int APART = 1200;
	private static final int SAME = 6000;
	/** One exchange in how many is about something the listener once told the guest. */
	private static final int TOLD = 3;

	/** When the last one was, and when each pair last talked. */
	private static long last = -APART;
	private static final Map<String, Long> PAIRS = new HashMap<>();
	/** The answer to come: who, in what words, and when. */
	private static @Nullable Reply reply;

	private record Reply(int entity, String who, Component words, long at, int to) {
	}

	private Asides() {
	}

	/** Gets on with an exchange, or starts one; true while one is under way, for greetings to wait. */
	static boolean tick(final Minecraft mc) {
		Reply waiting = reply;
		if (waiting != null) {
			if (Greetings.now() >= waiting.at()) {
				reply = null;
				if (mc.level.getEntity(waiting.entity()) instanceof ValleyFolk folk && folk.distanceTo(mc.player) < HEARD + 4.0) {
					Greetings.say(waiting.entity(), waiting.who(), waiting.words(), ANSWER, waiting.to());
				}
			}
			return true;
		}
		if (Greetings.now() - last < APART || Greetings.now() % 20 != 0) {
			return false;
		}
		List<ValleyFolk> near = mc.level.getEntitiesOfClass(ValleyFolk.class, mc.player.getBoundingBox().inflate(HEARD),
			f -> (Greetings.isGuest(f.id()) || Greetings.isCaller(f.id())) && !f.dozing());
		for (ValleyFolk one : near) {
			for (ValleyFolk other : near) {
				if (one == other || one.distanceTo(other) > TOGETHER || one.id().equals(other.id())) {
					continue;
				}
				String pair = one.id().compareTo(other.id()) < 0 ? one.id() + "/" + other.id() : other.id() + "/" + one.id();
				if (Greetings.now() - PAIRS.getOrDefault(pair, -SAME * 2L) < SAME) {
					continue;
				}
				start(one, other, pair);
				return true;
			}
		}
		return false;
	}

	private static void start(final ValleyFolk one, final ValleyFolk other, final String pair) {
		RandomSource random = one.getRandom();
		long now = Greetings.now();
		last = now;
		PAIRS.put(pair, now);
		Component name = Component.translatable("guest.woodland." + other.id());
		Component told = told(one.id(), name, random);
		Greetings.say(one.getId(), one.id(), told != null ? told
			: Component.translatable("aside.woodland." + one.id() + "." + (1 + random.nextInt(many("aside.woodland." + one.id()))), name), SAID, other.getId());
		reply = new Reply(other.getId(), other.id(), Component.translatable("reply.woodland." + other.id() + "." + (1 + random.nextInt(many("reply.woodland." + other.id())))),
			now + SAID + PAUSE, one.getId());
	}

	/**
	 * Now and then, something the one listening asked the guest about comes up: what they answered, passed on to a
	 * neighbour, as neighbours do.
	 */
	public static @Nullable Component told(final String id, final Component other, final RandomSource random) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || random.nextInt(TOLD) != 0) {
			return null;
		}
		Ledger person = Valley.of(mc.player);
		int which = 1 + random.nextInt(Questions.EACH);
		int answer = person.count("q/" + id + "." + which);
		if (answer == 0) {
			return null;
		}
		String key = id + "." + which;
		return Component.translatable("gossip.woodland." + id, other, mc.player.getDisplayName(), Component.translatable("topic.woodland." + key),
			Component.translatable("option.woodland.q." + key + (answer == 1 ? ".a" : ".b")));
	}

	/** How many lines are written under a key, numbered from one: guests have four openers, some callers three. */
	public static int many(final String key) {
		int n = 0;
		while (Language.getInstance().has(key + "." + (n + 1))) {
			n++;
		}
		return Math.max(1, n);
	}

	/** On leaving a world: nothing half said. */
	static void clear() {
		reply = null;
		last = -APART;
		PAIRS.clear();
	}
}
