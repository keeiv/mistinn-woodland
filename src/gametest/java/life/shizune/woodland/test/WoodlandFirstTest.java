package life.shizune.woodland.test;

import life.shizune.woodland.client.FirstSteps;
import life.shizune.woodland.guest.Story;
import life.shizune.woodland.nature.Naming;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.WoodlandBlocks;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Places;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.item.ItemStack;

/**
 * The first day's card says one plain thing at a time, and points the way: hang the heart, ring the bell, find something
 * nameless, take it to the desk, open the notebook; and then it is gone.
 */
public class WoodlandFirstTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, false)) {
			context.waitTicks(20);
			ValleyVisit.check("hang".equals(step(context)), "first, hang the bell's heart");
			// facing the bell the arrow points straight ahead, and with it behind, straight back
			ValleyVisit.check(FirstSteps.way(0.0, 10.0, 0.0F) == 0 && FirstSteps.way(0.0, 10.0, 180.0F) == 4 && FirstSteps.way(-10.0, 0.0, 0.0F) == 2,
				"the arrow points the way the bell is");
			visit.photo("first_hang");
			visit.on(p -> Story.hang(p, Places.BELL, p.level().getBlockState(Places.BELL)));
			context.waitTicks(10);
			ValleyVisit.check("ring".equals(step(context)), "then ring it");
			visit.on(p -> Story.ring(p, Places.BELL, p.level().getBlockState(Places.BELL)));
			context.waitTicks(10);
			ValleyVisit.check("find".equals(step(context)), "then find something without a name");
			Species flower = Species.all().stream().filter(s -> s.kind() == Species.Kind.FIND).findFirst().orElseThrow();
			visit.on(p -> p.getInventory().add(new ItemStack(WoodlandItems.SPECIES.get(flower.id()))));
			context.waitTicks(10);
			ValleyVisit.check("desk".equals(step(context)), "and with it in the pouch, take it to the desk");
			visit.stand(Places.DESK.getX() + 0.5, Places.DESK.getY(), Places.DESK.getZ() + 3.5, 180.0F, 20.0F);
			context.waitTicks(10);
			visit.photo("first_desk");
			visit.on(p -> {
				ItemStack held = p.getInventory().getItem(p.getInventory().findSlotMatchingItem(new ItemStack(WoodlandItems.SPECIES.get(flower.id()))));
				Naming.write(p, held, Places.DESK);
			});
			context.waitTicks(10);
			ValleyVisit.check("book".equals(step(context)), "then open the notebook");
			context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("opened", "", 1)));
			context.waitTicks(10);
			ValleyVisit.check(step(context) == null, "and after that the card is gone");
			ValleyVisit.check(visit.server(p -> Valley.of(p).has(Valley.READ_BOOK)), "for good: it is kept with the player");
			ValleyVisit.check(visit.server(p -> p.level().getBlockState(Places.DESK).is(WoodlandBlocks.NAME_DESK)), "and the desk is where the card said it was");
		}
	}

	private static String step(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> {
			FirstSteps.Step step = FirstSteps.now(Valley.of(mc.level), Valley.of(mc.player), mc.player);
			return step == null ? null : step.id();
		});
	}
}
