package life.shizune.woodland.test;

import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.net.Ask;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** What sets the two modes apart: who is at home, and who may switch creative on. Nonsense asked of the server does nothing. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandModesTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit story = new ValleyVisit(context, false)) {
			ask(context, "creative", "");
			ValleyVisit.check(story.server(ServerPlayer::gameMode) == GameType.SURVIVAL, "a story world has no creative switch");
			ask(context, "sell", "Not An Id!");
			ValleyVisit.check(context.computeOnClient(mc -> mc.getConnection() != null && mc.level != null), "an id that is none is let pass");
		}
		try (ValleyVisit free = new ValleyVisit(context, true)) {
			free.stand(0.5, 67.0, 14.5, 180.0F, 0.0F);
			context.waitTicks(60);
			ValleyVisit.check(free.server(p -> Rounds.find(GuestKind.WHORL) != null && Rounds.find(GuestKind.BURR) != null), "in a free world people are at home from the start");
			ask(context, "creative", "");
			ValleyVisit.check(free.server(ServerPlayer::gameMode) == GameType.CREATIVE, "creative is switched on");
			ask(context, "creative", "");
			ValleyVisit.check(free.server(ServerPlayer::gameMode) == GameType.SURVIVAL, "and off again");
			free.command("gamemode spectator @a");
			ask(context, "creative", "");
			ValleyVisit.check(free.server(ServerPlayer::gameMode) == GameType.SPECTATOR, "somebody watching stays so");
		}
	}

	private static void ask(final ClientGameTestContext context, final String what, final String about) {
		context.runOnClient(mc -> ClientPlayNetworking.send(new Ask(what, about, 1)));
		context.waitTicks(10);
	}
}
