package life.shizune.woodland.state;

import java.util.function.UnaryOperator;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.world.Isles;
import life.shizune.woodland.world.Zone;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The two ledgers: the valley's, which everybody in the world shares (its mode, the words given back, how far the bell
 * carries, who lives here, what has been built), and each person's own (friendships, chestnuts, what was said to them).
 */
public final class Valley {
	/** The world is played freely: the whole valley is open and everybody is there. */
	public static final String FREE = "mode/free";
	/** The valley keeps the clock on the wall instead of the forest's own days. */
	public static final String OWN_CLOCK = "clock/own";
	/** The bell has its heart again. */
	public static final String HUNG = "beat/hung";
	/** The bell has been rung, and the day has begun. */
	public static final String RUNG = "beat/rung";
	/** The old keeper has come home. */
	public static final String HOME = "beat/home";
	public static final String CHESTNUTS = "chestnuts";
	/** Somebody has opened their notebook at least once (kept with them). */
	public static final String READ_BOOK = "seen/book";

	/** Words that must be given back before the bell carries over the next part of the valley. */
	private static final int[] GATES = {0, 4, 10, 17, 24, 30};

	private static final AttachmentType<Ledger> WORLD = AttachmentRegistry.<Ledger>builder()
		.persistent(Ledger.CODEC).syncWith(Ledger.STREAM, AttachmentSyncPredicate.all()).buildAndRegister(Woodland.id("valley"));
	private static final AttachmentType<Ledger> PERSON = AttachmentRegistry.<Ledger>builder()
		.persistent(Ledger.CODEC).copyOnDeath().syncWith(Ledger.STREAM, AttachmentSyncPredicate.targetOnly()).buildAndRegister(Woodland.id("person"));

	/** The valley's ledger as last seen on this side: an item's name is asked for where no world is at hand. */
	private static volatile Ledger latest = Ledger.EMPTY;

	private Valley() {
	}

	/** Loads the class, so that both attachments exist before anybody joins. */
	public static void init() {
	}

	public static Ledger of(final Level level) {
		return level.getAttachedOrElse(WORLD, Ledger.EMPTY);
	}

	public static Ledger of(final MinecraftServer server) {
		return of(server.overworld());
	}

	public static Ledger of(final Player player) {
		return player.getAttachedOrElse(PERSON, Ledger.EMPTY);
	}

	/** The sea in the fog is another world, and reads from the same book. */
	public static void mirror(final MinecraftServer server) {
		ServerLevel sea = Isles.sea(server);
		if (sea != null) {
			sea.setAttached(WORLD, of(server));
		}
	}

	public static void change(final MinecraftServer server, final UnaryOperator<Ledger> change) {
		Ledger before = of(server);
		Ledger after = change.apply(before);
		if (after != before) {
			server.overworld().setAttached(WORLD, after);
			mirror(server);
		}
		latest = after;
	}

	public static void change(final Player player, final UnaryOperator<Ledger> change) {
		Ledger before = of(player);
		Ledger after = change.apply(before);
		if (after != before) {
			player.setAttached(PERSON, after);
		}
	}

	/** Keeps what items are called in step with the world being played. */
	public static void see(final Ledger ledger) {
		latest = ledger;
	}

	/** Whether the word for something can be said again. */
	public static boolean known(final String species) {
		return latest.has("name/" + species);
	}

	/** How many parts of the valley the bell carries over. */
	public static int parts(final Ledger valley) {
		if (valley.has(FREE)) {
			return Zone.values().length;
		}
		return Math.max(1, valley.count("parts"));
	}

	/** The words needed for the next part, or zero when the whole valley is open. */
	public static int nextGate(final Ledger valley) {
		int parts = parts(valley);
		return parts >= GATES.length ? 0 : GATES[parts];
	}

	/** Chestnuts in somebody's pouch, more or fewer. */
	public static void pay(final Player player, final int chestnuts) {
		change(player, l -> l.with(CHESTNUTS, Math.max(0, l.count(CHESTNUTS) + chestnuts)));
	}
}
