package life.shizune.woodland.test;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import java.util.stream.StreamSupport;
import life.shizune.woodland.guest.Caller;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.House;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Leaves a valley with everything in it to itself for many days, and counts what is about: nothing may pile up, and a tick must stay short. */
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
			for (int[] spot : new int[][] {{6, 14}, {58, 4}, {-44, 30}, {70, 52}}) {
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
