package life.shizune.woodland.guest;

import java.util.EnumMap;
import java.util.Map;
import life.shizune.woodland.registry.WoodlandEntities;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Hall;
import life.shizune.woodland.world.Places;
import life.shizune.woodland.world.Store;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Where everybody is by the hour. Guests are not kept in the save: wherever somebody comes, whoever would be there at
 * that hour is there, so nobody is ever lost or met twice.
 */
public final class Rounds {
	/** When the fire is sat round. */
	public static final double TEA_FROM = 18.3;
	public static final double TEA_TO = 21.5;

	/** Between the stools, as many as there are guests. */
	private static final int[][] SEATS = {{-2, -4}, {4, -2}, {2, 4}, {-4, 2}, {2, -4}, {-4, -2}, {0, -4}, {-2, 4}, {4, 2}};

	/** Further than this from anybody, a guest can be moved without anybody seeing it go. */
	private static final double UNSEEN = 48.0;
	private static final Map<GuestKind, GuestEntity> OUT = new EnumMap<>(GuestKind.class);

	private Rounds() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> OUT.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 0) {
				send(server);
			}
		});
	}

	/** The guest out in the world now, if it is near anybody. */
	public static @Nullable GuestEntity find(final GuestKind kind) {
		GuestEntity guest = OUT.get(kind);
		return guest == null || guest.isRemoved() ? null : guest;
	}

	public static boolean teaHour(final double hour) {
		return hour >= TEA_FROM && hour < TEA_TO;
	}

	private static void send(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		Ledger valley = Valley.of(server);
		for (GuestKind kind : GuestKind.values()) {
			GuestEntity guest = find(kind);
			if (!kind.here(valley)) {
				if (guest != null) {
					guest.discard();
				}
				continue;
			}
			BlockPos at = target(kind, level);
			if (guest == null) {
				if (level.isPositionEntityTicking(at)) {
					GuestEntity made = new GuestEntity(WoodlandEntities.GUEST, level);
					made.kind(kind);
					made.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
					if (level.addFreshEntity(made)) {
						OUT.put(kind, made);
					}
				}
			} else if (!level.isPositionEntityTicking(guest.blockPosition()) && level.isPositionEntityTicking(at) && level.getNearestPlayer(guest, UNSEEN) == null) {
				// left standing where nobody is, it cannot walk; where it is wanted somebody is, so it is simply there
				guest.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, guest.getYRot(), 0.0F);
			}
		}
	}

	/** Whether it is asleep on its feet at this hour. The moth turns the day round. */
	public static boolean dozing(final GuestKind kind, final double hour) {
		return kind == GuestKind.NIGHTPOST ? hour >= 8.0 && hour < 17.0 : hour >= 23.0 || hour < 5.5;
	}

	/** Where a guest is, or is on its way to. */
	public static BlockPos target(final GuestKind kind, final Level level) {
		BlockPos hidden = Hiding.at(kind);
		if (hidden != null) {
			return hidden;
		}
		double hour = Almanac.hour(level);
		if (teaHour(hour) || Evening.now(level) != null) {
			return seat(kind);
		}
		BlockPos contest = Contest.spot(kind, level);
		if (contest != null) {
			return contest;
		}
		BlockPos busy = Happenings.gather(kind, level);
		if (busy != null) {
			return busy;
		}
		// after tea two of them go and look at the shadows before bed
		Ledger valley = Valley.of(level);
		if (hour >= TEA_TO && hour < 23.0 && Hall.stage(valley) > 0 && kind != GuestKind.NIGHTPOST) {
			int turn = Math.floorMod(Almanac.day(level) * 2 - kind.ordinal(), GuestKind.values().length);
			if (turn < 2) {
				return Hall.INSIDE.offset(-4 * turn, 0, -turn);
			}
		}
		if (Homes.late(hour) && Homes.has(kind, valley)) {
			return Homes.nook(kind).bed();
		}
		// around noon every other one drops in on somebody who has stayed in, a different somebody each day
		if (Visits.today(level) == kind) {
			return Places.COTTAGE;
		}
		if (hour >= 11.5 && hour < 14.0 && !staysIn(kind, level)) {
			GuestKind host = GuestKind.values()[Math.floorMod(Almanac.day(level) * 3 + kind.ordinal() * 5, GuestKind.values().length)];
			if (staysIn(host, level) && host.here(valley) && Visits.today(level) != host) {
				return home(host, valley).offset(kind.ordinal() % 2 == 0 ? 1 : -1, 0, host == GuestKind.BURR ? -2 : 1);
			}
		}
		return home(kind, valley);
	}

	private static boolean staysIn(final GuestKind kind, final Level level) {
		return kind == GuestKind.WHORL || kind == GuestKind.NIGHTPOST || Math.floorMod(Almanac.day(level) + kind.ordinal(), 2) == 0;
	}

	/** Where a guest spends its day: for the shopkeeper, behind whatever counter there is now. */
	static BlockPos home(final GuestKind kind, final Ledger valley) {
		return kind == GuestKind.BURR ? Store.keeper(valley) : kind.place;
	}

	/** A place in the ring round the fire; the stool at the south side is left for whoever comes to listen. */
	static BlockPos seat(final GuestKind kind) {
		int[] seat = SEATS[kind.ordinal() % SEATS.length];
		return Places.FIRE.offset(seat[0], 0, seat[1]);
	}
}
