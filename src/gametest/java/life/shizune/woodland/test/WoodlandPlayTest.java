package life.shizune.woodland.test;

import life.shizune.woodland.client.screen.BrewScreen;
import life.shizune.woodland.client.screen.TalkScreen;
import life.shizune.woodland.client.screen.TuneScreen;
import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.guest.Song;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** A song learnt and played, and everybody's cup of tea. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandPlayTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.command("gamerule advance_time false");
			visit.command("gamerule advance_weather false");
			for (Song song : Song.values()) {
				visit.command("time set " + ((song.ordinal() + 2) * 24000 + 4000));
				stand(visit, GuestKind.PATTER);
				context.waitTicks(30);
				context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("tune", "patter", 1)));
				context.waitFor(mc -> mc.gui.screen() instanceof TuneScreen, 100);
				if (song == Song.GREET) {
					context.waitTicks(27);
					visit.photo("play_listen");
					context.waitTicks(40);
					press(context, 4);
					context.waitTicks(80);
				}
				for (int reach = 3; reach <= 6; reach++) {
					context.waitTicks(song == Song.GREET && reach == 3 ? 10 : 26 + reach * 9 + 12);
					for (int i = 0; i < reach; i++) {
						press(context, song.notes.charAt(i) - '0');
						context.waitTicks(2);
					}
				}
				context.waitFor(mc -> mc.gui.screen() instanceof TalkScreen, 200);
				ValleyVisit.check(visit.server(p -> song.known(Valley.of(p))), "learnt " + song);
				int pieces = song.ordinal() + 1;
				ValleyVisit.check(visit.server(p -> Valley.of(p).has("piece/dawn") && Valley.of(p).many("piece/") == pieces), "and one more piece for the gramophone: " + pieces);
				if (song == Song.GREET) {
					visit.photo("play_learnt");
				}
				context.setScreen(() -> null);
			}
			ValleyVisit.check(visit.server(p -> p.getInventory().countItem(WoodlandItems.FLUTE) == 1
				&& p.getInventory().countItem(WoodlandItems.MEDALS.get("medal_drum")) == 1), "and a flute to keep");
			visit.on(p -> {
				p.getInventory().clearContent();
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WoodlandItems.FLUTE));
				WoodlandItems.FLUTE.use(p.level(), p, InteractionHand.MAIN_HAND);
			});
			context.waitFor(mc -> mc.gui.screen() instanceof TuneScreen, 100);
			sing(context, Song.RAIN);
			visit.photo("play_flute");
			ValleyVisit.check(visit.server(p -> p.level().getWeatherData().isRaining()), "it rains when it is asked to");
			sing(context, Song.HOME);
			ValleyVisit.check(visit.server(p -> p.position().distanceTo(new Vec3(17.5, 66.0, -2.5)) < 2.0), "and home is six notes away");
			context.setScreen(() -> null);
			visit.command("weather clear");
			tea(context, visit);
		}
	}

	private static void tea(final ClientGameTestContext context, final ValleyVisit visit) {
		stand(visit, GuestKind.KETTLE);
		context.waitTicks(30);
		context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("brew", "kettle", 1)));
		context.waitFor(mc -> mc.gui.screen() instanceof BrewScreen, 100);
		context.waitTicks(5);
		visit.photo("play_brew_leaf");
		context.runOnClient(mc -> ((BrewScreen) mc.gui.screen()).choose(3));
		context.runOnClient(mc -> ((BrewScreen) mc.gui.screen()).pour(true));
		context.waitTicks(28);
		visit.photo("play_brew_pour");
		context.runOnClient(mc -> ((BrewScreen) mc.gui.screen()).pour(false));
		context.waitTicks(70);
		visit.photo("play_brew_wait");
		context.runOnClient(mc -> ((BrewScreen) mc.gui.screen()).pour(true));
		context.waitFor(mc -> mc.gui.screen() instanceof TalkScreen, 100);
		ValleyVisit.check(visit.server(p -> Valley.of(p).has("cup/kettle")), "that was the tea maker's own cup");
		for (int cup = 0; cup < 36; cup++) {
			int which = cup;
			context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("brewed", "kettle", which + 1)));
			context.waitTicks(2);
		}
		context.waitTicks(20);
		ValleyVisit.check(visit.server(p -> Valley.of(p).many("cup/") == GuestKind.values().length), "everybody has a cup somewhere among them");
		context.setScreen(() -> null);
	}

	private static void sing(final ClientGameTestContext context, final Song song) {
		for (char note : song.notes.toCharArray()) {
			press(context, note - '0');
			context.waitTicks(3);
		}
		context.waitTicks(10);
	}

	private static void press(final ClientGameTestContext context, final int pad) {
		context.runOnClient(mc -> ((TuneScreen) mc.gui.screen()).play(pad));
	}

	private static void stand(final ValleyVisit visit, final GuestKind kind) {
		visit.on(p -> {
			GuestEntity guest = Rounds.find(kind);
			p.connection.teleport(guest.getX(), guest.getY(), guest.getZ() + 2.5, 180.0F, 5.0F);
		});
	}
}
