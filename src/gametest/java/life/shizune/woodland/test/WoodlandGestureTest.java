package life.shizune.woodland.test;

import life.shizune.woodland.client.screen.GestureScreen;
import life.shizune.woodland.guest.Gesture;
import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Ten gestures, each seen from the front, and a guest who answers. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandGestureTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.command("gamerule advance_time false");
			visit.command("time set 4000");
			visit.command("clear @a");
			visit.stand(17.5, 66.0, -2.5, 0.0F, 8.0F);
			context.setScreen(GestureScreen::new);
			context.waitTicks(3);
			visit.photo("gesture_screen");
			context.setScreen(() -> null);
			for (Gesture gesture : Gesture.values()) {
				context.waitTicks(10);
				context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("gesture", gesture.id(), 1)));
				context.waitTicks(24);
				visit.photo("gesture_" + gesture.id());
			}
			ValleyVisit.check(visit.server(p -> Valley.of(p).many("gesture/") == Gesture.values().length), "all ten have been made");
			ValleyVisit.check(context.computeOnClient(mc -> !mc.options.getCameraType().isFirstPerson()), "one sees oneself meanwhile");
			context.waitTicks(80);
			ValleyVisit.check(context.computeOnClient(mc -> mc.options.getCameraType().isFirstPerson()), "and then looks out again");
			visit.on(p -> {
				GuestEntity burr = Rounds.find(GuestKind.BURR);
				p.connection.teleport(burr.getX() + 2.5, burr.getY(), burr.getZ() + 1.0, 110.0F, 5.0F);
			});
			context.waitTicks(30);
			context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("gesture", "dance", 1)));
			context.waitTicks(58);
			visit.photo("gesture_answer");
			ValleyVisit.check(visit.server(p -> Valley.of(p).many("gestured/") > 0 || Valley.of(p).count("gestured/burr") > 0), "a guest answers");
		}
	}
}
