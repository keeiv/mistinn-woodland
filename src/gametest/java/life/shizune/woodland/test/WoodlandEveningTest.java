package life.shizune.woodland.test;

import java.util.List;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.Errands;
import life.shizune.woodland.guest.Evening;
import life.shizune.woodland.guest.Goods;
import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.guest.Story;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.House;
import life.shizune.woodland.world.Places;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The valley's own evenings, each rung in and looked at; somebody at the door at noon; what the shopkeeper wants above all. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandEveningTest implements FabricClientGameTest {
	private static final int DAY = 24000;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.command("gamerule advance_time false");
			for (Evening evening : Evening.values()) {
				evening(context, visit, evening);
			}
			noon(context, visit);
			overheard(context, visit);
			wanted(context, visit);
		}
	}

	private static void evening(final ClientGameTestContext context, final ValleyVisit visit, final Evening evening) {
		visit.command("time set " + ((evening.ordinal() + 1) * DAY + 12600));
		visit.stand(1.5, 66, 13.5, 180.0F, 5.0F);
		context.waitTicks(60);
		visit.on(p -> {
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WoodlandItems.EVENINGS.get(evening.item)));
			Story.ring(p, Places.BELL, p.level().getBlockState(Places.BELL));
			ValleyVisit.check(Evening.now(p.level()) == evening, evening + " begins");
			ValleyVisit.check(p.getMainHandItem().isEmpty(), "and takes what it was rung with");
		});
		context.waitTicks(100);
		visit.photo("eve_" + evening.id() + "_told");
		context.waitTicks(evening == Evening.BOATS ? 460 : 300);
		if (evening == Evening.BOATS || evening == Evening.SPARKS) {
			visit.stand(9.5, 67, 22.5, -135.0F, evening == Evening.BOATS ? 16.0F : -22.0F);
			context.waitTicks(40);
		}
		visit.photo("eve_" + evening.id());
		visit.on(p -> {
			GuestEntity whorl = Rounds.find(GuestKind.WHORL);
			Errands.talk(p, whorl);
			ValleyVisit.check(Valley.of(p).count("evetalk/whorl") > 0, "everybody has something to say about it");
		});
		context.setScreen(() -> null);
		visit.stand(1.5, 66, 13.5, 180.0F, 5.0F);
		visit.command("time set " + ((evening.ordinal() + 1) * DAY + 17000));
		context.waitTicks(40);
		ValleyVisit.check(visit.server(p -> Evening.now(p.level()) == null && p.getInventory().countItem(WoodlandItems.PHOTOGRAPH) == 1), "afterwards there is a photograph");
		visit.on(p -> Woodland.LOGGER.info("[woodland test] {}", p.getInventory().getNonEquipmentItems().stream().filter(s -> !s.isEmpty()).map(s -> s.getHoverName().getString()).toList()));
	}

	private static void noon(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.on(p -> Valley.change(p.level().getServer(), l -> l.with(House.SITE.wanted(), 1).with(House.SITE.built(), 1)));
		visit.stand(17.5, 66, -2.5, 180.0F, 0.0F);
		int came = 0;
		for (int day = 20; day < 29; day++) {
			visit.command("time set " + (day * DAY + 6200));
			context.waitTicks(130);
			int before = came;
			came += visit.server(p -> {
				GuestEntity guest = null;
				for (GuestKind kind : GuestKind.values()) {
					GuestEntity out = Rounds.find(kind);
					if (out != null && Rounds.target(kind, p.level()).equals(Places.COTTAGE)) {
						guest = out;
					}
				}
				if (guest == null) {
					return 0;
				}
				guest.snapTo(Places.COTTAGE.getX() + 0.5, Places.COTTAGE.getY(), Places.COTTAGE.getZ() + 0.5);
				p.connection.teleport(17.5, 66.0, -4.5, 180.0F, 5.0F);
				Errands.talk(p, guest);
				return Valley.of(p).count("visited") == Almanac.day(p.level()) + 1 ? 1 : 0;
			});
			context.waitTicks(60);
			if (before == 0 && came == 1) {
				visit.photo("eve_visit");
			}
			context.setScreen(() -> null);
		}
		ValleyVisit.check(came >= 3, "people come to see the house, " + came + " times in nine days");
	}

	private static void overheard(final ClientGameTestContext context, final ValleyVisit visit) {
		int heard = 0;
		for (int day = 50; day < 60 && heard == 0; day++) {
			visit.command("time set " + (day * DAY + 7000));
			for (GuestKind kind : List.of(GuestKind.RINGLET, GuestKind.BURR, GuestKind.KETTLE, GuestKind.FROND)) {
				int today = day + 1;
				visit.stand(kind.place.getX() + 0.5, kind.place.getY() + 1, kind.place.getZ() + 3.5, 180.0F, 10.0F);
				context.waitTicks(150);
				heard += visit.server(p -> Valley.of(p).count("overheard")) == today ? 1 : 0;
				if (heard > 0) {
					visit.photo("eve_overheard");
					break;
				}
			}
		}
		ValleyVisit.check(heard > 0, "two of them are heard talking");
	}

	private static void wanted(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.on(p -> Species.all().forEach(species -> Valley.change(p.level().getServer(), l -> l.with("name/" + species.id()))));
		visit.command("time set " + (40 * DAY + 3000));
		visit.stand(-12.5, 66, 15.5, 90.0F, 5.0F);
		context.waitTicks(80);
		visit.on(p -> Errands.openShop(p));
		context.waitTicks(10);
		Item wanted = visit.server(p -> Goods.wanted(Valley.of(p.level())));
		ValleyVisit.check(wanted != null, "something is wanted");
		visit.on(p -> p.getInventory().add(new ItemStack(wanted, 2)));
		context.waitTicks(10);
		visit.photo("eve_wanted");
		int before = visit.server(p -> Valley.of(p).count(Valley.CHESTNUTS));
		visit.on(p -> {
			GuestEntity burr = Rounds.find(GuestKind.BURR);
			p.connection.teleport(burr.getX(), burr.getY(), burr.getZ() + 2.0, 180.0F, 5.0F);
		});
		context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("sell", Goods.id(wanted), 2)));
		context.waitTicks(20);
		ValleyVisit.check(visit.server(p -> Valley.of(p).count(Valley.CHESTNUTS)) == before + Goods.price(wanted) * 4, "and the first one pays three times over");
		context.setScreen(() -> null);
	}
}
