package life.shizune.woodland.test;

import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * The game opens with the mod on it and a valley can be walked into: the client starts, a story world is made from the
 * mode screen, the traveller stands in it, the snail is at home and the client sees it. Short on purpose: it is the
 * check CI runs on every pull request, on a machine without a graphics card.
 */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandSmokeTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.takeScreenshot("title");
		try (ValleyVisit visit = new ValleyVisit(context, false)) {
			visit.photo("arrival");
			context.runOnClient(mc -> mc.gui.setScreen(null));
			ValleyVisit.check(visit.server(p -> Valley.of(p).has("arrived")), "the traveller has arrived");
			visit.stand(-12.5, 66.0, -6.5, 130.0F, 5.0F);
			context.waitTicks(40);
			ValleyVisit.check(context.computeOnClient(mc -> mc.level.getEntitiesOfClass(GuestEntity.class, mc.player.getBoundingBox().inflate(32.0)).size()) == 1,
				"the client sees the snail, the only one left before the bell rings");
			visit.photo("house");
		}
	}
}
