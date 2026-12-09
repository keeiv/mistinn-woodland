package life.shizune.woodland.test;

import life.shizune.woodland.client.screen.WriteScreen;
import life.shizune.woodland.guest.OwnLetter;
import life.shizune.woodland.guest.Post;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Hall;
import life.shizune.woodland.world.Rim;
import life.shizune.woodland.world.ValleyShape;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** A letter to oneself is written at the box and comes when it was meant to; the hall, once whole, has two more on its walls. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandOwnTest implements FabricClientGameTest {
	private static final int G = ValleyShape.GROUND;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, false)) {
			visit.command("gamerule send_command_feedback false");
			visit.on(p -> Valley.change(p.level().getServer(), l -> l.with(Valley.HUNG).with(Valley.RUNG)));
			letter(context, visit);
			pair(context, visit);
		}
	}

	private static void letter(final ClientGameTestContext context, final ValleyVisit visit) {
		Vec3 box = Vec3.atCenterOf(Rim.MAILBOX);
		visit.on(p -> {
			p.getInventory().setSelectedSlot(4);
			p.connection.teleport(box.x, Rim.MAILBOX.getY(), box.z + 1.8, 180.0F, 35.0F);
		});
		context.waitTicks(30);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(WriteScreen.class);
		context.getInput().typeChars("The pond was quiet. Harmony hummed, and everybody stopped to hear. Do you still remember the tune?");
		context.waitTicks(3);
		visit.photo("own_write");
		context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("post", "The pond was quiet. Harmony hummed, and everybody stopped to hear.\nDo you still remember the tune?", 2)));
		context.setScreen(() -> null);
		context.waitTicks(50);
		ValleyVisit.check(visit.server(p -> OwnLetter.of(p).size() == 1 && !Valley.of(p).has("post/own")), "it is on its way and not here yet");
		visit.command("time add 168000");
		context.waitTicks(60);
		ValleyVisit.check(visit.server(p -> Valley.of(p).has("post/own")), "seven days later it is in the box");
		// other post may have come with it
		for (int i = 0; i < 6 && !visit.server(p -> OwnLetter.of(p).getFirst().order() > 0); i++) {
			visit.on(Post::open);
			context.waitTicks(5);
		}
		ValleyVisit.check(visit.server(p -> OwnLetter.of(p).getFirst().order() > 0), "and it can be read");
		context.waitTicks(5);
		visit.photo("own_read");
		context.setScreen(() -> null);
	}

	private static void pair(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.on(p -> {
			Valley.change(p.level().getServer(), l -> {
				Ledger all = l;
				for (Species species : Species.all()) {
					all = all.with("name/" + species.id());
				}
				return all;
			});
			Hall.SITE.rebuild(p.level(), 0, 3);
		});
		visit.command("time set 14000");
		BlockPos lamp = Hall.INSIDE.offset(-2, 0, -3);
		for (int i = 0; i < 4; i++) {
			double angle = visit.server(p -> Math.floorMod(p.level().getGameTime(), 1_728_000L) * 0.0011);
			// a place between the lamp and the wall they are on now
			visit.stand(lamp.getX() + 0.5 + Math.cos(angle + 0.5) * 1.8, G + 1, lamp.getZ() + 0.5 + Math.sin(angle + 0.5) * 1.8, (float) Math.toDegrees(angle) - 90.0F, 5.0F);
			visit.photo("own_pair" + i);
			context.waitTicks(260);
		}
	}
}
