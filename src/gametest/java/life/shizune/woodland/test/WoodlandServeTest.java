package life.shizune.woodland.test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import life.shizune.woodland.client.title.ModeSelectScreen;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Places;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldBuilder;
import net.minecraft.world.phys.Vec3;

/**
 * The valley on a dedicated server, joined the way a player joins one: the same story as in {@link WoodlandStoryTest},
 * and then the same valley again for somebody who left and came back. Only run with {@code -Peula}, by somebody who
 * agrees to the Minecraft EULA.
 */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandServeTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass()) || !Boolean.getBoolean("woodland.eula")) {
			return;
		}
		try {
			Files.writeString(Path.of("eula.txt"), "eula=true");
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		Properties properties = new Properties();
		properties.setProperty("level-type", "woodland:valley");
		properties.setProperty("level-name", "served");
		properties.setProperty("spawn-protection", "0");
		// the world is made on the client's own screen, so it is there that the valley is chosen, as a player chooses it
		TestWorldBuilder valley = context.worldBuilder().adjustSettings(state -> state.getNormalPresetList().stream()
			.filter(type -> type.preset() != null && type.preset().is(ModeSelectScreen.PRESET)).findFirst().ifPresent(state::setWorldType));
		try (TestDedicatedServerContext server = valley.createServer(properties)) {
			try (ValleyVisit visit = new ValleyVisit(context, server)) {
				ValleyVisit.check(visit.server(p -> p.level().getServer().isDedicatedServer() && !Valley.of(p.level()).has(Valley.FREE)), "a story valley on a dedicated server");
				ValleyVisit.check(visit.server(p -> p.position().distanceTo(Vec3.atBottomCenterOf(Places.ARRIVAL)) < 6.0), "somebody new arrives where one arrives");
				visit.photo("serve_arrival");
				WoodlandStoryTest.play(context, visit);
				visit.on(p -> Valley.change(p, l -> l.with(Valley.CHESTNUTS, 1234)));
			}
			try (ValleyVisit visit = new ValleyVisit(context, server)) {
				ValleyVisit.check(visit.server(p -> Valley.of(p).count(Valley.CHESTNUTS)) == 1234 && visit.server(p -> Valley.of(p.level()).has(Valley.HOME)), "all of it is there the next time");
				context.waitFor(mc -> Valley.of(mc.player).count(Valley.CHESTNUTS) == 1234 && Valley.of(mc.level).has(Valley.HOME), 200);
				visit.photo("serve_back");
			}
		}
	}
}
