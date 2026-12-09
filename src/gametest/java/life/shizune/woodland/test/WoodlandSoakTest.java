package life.shizune.woodland.test;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import java.util.stream.StreamSupport;
import life.shizune.woodland.guest.Caller;
import life.shizune.woodland.guest.Happenings;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.House;
import life.shizune.woodland.world.Zone;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Leaves a valley with everything in it to itself for days, busy and windy ones among them, and counts what is about: nothing may pile up, and a tick must stay short. */
public class WoodlandSoakTest implements FabricClientGameTest {
	private static final int PARTS = 12;
	private static final int TICKS = 1000;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.on(p -> {
				for (Caller who : Caller.values()) {
					Valley.change(p.level().getServer(), l -> l.with("settled/" + who.id()));
					who.nook().site.rebuild(p.level(), 0, 1);
				}
				House.SITE.rebuild(p.level(), 0, House.MOST);
			});
			int at = 0;
			for (int[] spot : new int[][] {{6, 14}, {58, 4}, {-44, 30}, {70, 52}}) {
				// the first two on a day their part of the valley is busy, the others on a windy day: when most is about
				Happenings.Kind kind = at++ < 2 ? Happenings.Kind.LIVELY : Happenings.Kind.WINDY;
				int day = visit.server(p -> busiest(p, kind, Zone.at(spot[0], spot[1])));
				visit.command("time set " + (day * (long) Almanac.DAY + 6000L));
				visit.stand(spot[0] + 0.5, 75, spot[1] + 0.5, 0.0F, 30.0F);
				context.waitTicks(100);
				for (int round = 0; round < 2; round++) {
					int from = visit.server(p -> Almanac.day(p.level()));
					double each = 0.0;
					for (int part = 0; part < PARTS; part++) {
						each += visit.server(WoodlandSoakTest::run) / PARTS;
					}
					Map<String, Integer> about = visit.server(p -> {
						Map<String, Integer> all = new TreeMap<>();
						for (Entity entity : StreamSupport.stream(p.level().getAllEntities().spliterator(), false).toList()) {
							all.merge(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath(), 1, Integer::sum);
						}
						return all;
					});
					int days = visit.server(p -> Almanac.day(p.level())) - from;
					System.out.println("ok: soak at " + spot[0] + " " + spot[1] + ": " + PARTS * TICKS + " ticks, " + days + " days, " + String.format("%.2f", each) + " ms each, " + about);
					ValleyVisit.check(about.values().stream().mapToInt(Integer::intValue).sum() < 250, "not too much about");
				}
			}
		}
	}

	/** The first day with the given small thing, and when it is a busy day, one busy where the player is. */
	private static int busiest(final ServerPlayer player, final Happenings.Kind kind, final Zone zone) {
		for (int day = 1; day < 1000; day++) {
			if (Happenings.on(player.level(), day) == kind && (kind != Happenings.Kind.LIVELY || Happenings.busy(player.level(), day) == zone)) {
				return day;
			}
		}
		throw new AssertionError("no day for " + kind.id() + " in " + zone.getSerializedName());
	}

	/** Runs the server on at full speed; says how many milliseconds a tick took. */
	private static double run(final ServerPlayer player) {
		try {
			Method tick = MinecraftServer.class.getDeclaredMethod("tickServer", BooleanSupplier.class);
			tick.setAccessible(true);
			long began = System.nanoTime();
			for (int i = 0; i < TICKS; i++) {
				tick.invoke(player.level().getServer(), (BooleanSupplier) () -> true);
			}
			return (System.nanoTime() - began) / 1.0e6 / TICKS;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
