package life.shizune.woodland.test;

import life.shizune.woodland.guest.Caller;
import life.shizune.woodland.guest.CallerEntity;
import life.shizune.woodland.guest.Callers;
import life.shizune.woodland.guest.Goods;
import life.shizune.woodland.nature.Stars;
import life.shizune.woodland.nature.WildEntity;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Those who pass through: each comes in turn, waits to be spoken to, trades, tells its tales and goes on; a star falls; the hats are worn. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandCallerTest implements FabricClientGameTest {
	private static final int DAY = 24000;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.on(p -> Valley.change(p, l -> l.with(Valley.CHESTNUTS, 5000)));
			for (int i = 0; i < Caller.values().length; i++) {
				this.meet(context, visit, Caller.values()[i], i + 2);
			}
			this.stars(context, visit);
			this.hats(context, visit);
		}
	}

	private void meet(final ClientGameTestContext context, final ValleyVisit visit, final Caller who, final int day) {
		visit.command("time set " + (day * 2 * DAY + 4000));
		visit.stand(5.5, 66, 2.5, -60.0F, 10.0F);
		context.waitFor(mc -> !mc.level.getEntitiesOfClass(CallerEntity.class, mc.player.getBoundingBox().inflate(20.0), c -> c.kind() == who).isEmpty(), 400);
		visit.on(p -> {
			CallerEntity caller = Callers.find();
			p.connection.teleport(caller.getX() - 2.6, caller.getY(), caller.getZ(), -90.0F, 8.0F);
			caller.interact(p, InteractionHand.MAIN_HAND, caller.position());
			caller.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
			caller.setYBodyRot(caller.getYRot());
		});
		context.waitTicks(60);
		visit.photo("caller_" + who.id());
		visit.on(p -> Callers.answer(p, "trade", who.id()));
		context.waitTicks(10);
		visit.photo("caller_" + who.id() + "_wares");
		context.setScreen(() -> null);
		visit.on(p -> {
			Goods.Ware ware = who.wares.getFirst();
			Callers.trade(p, who.id(), Goods.id(ware.item()), 1, true);
			ValleyVisit.check(p.getInventory().countItem(ware.item()) == ware.many(), who + " sells what it has");
			Callers.answer(p, "tale", who.id());
			Callers.answer(p, "tale", who.id());
			ValleyVisit.check(Valley.of(p).count("told/" + who.id()) == 1, who + " tells one tale a visit");
		});
		if (who == Caller.TALLY) {
			visit.on(p -> {
				p.getInventory().add(new ItemStack(WoodlandItems.STAR_SHARD, 12));
				for (int i = 0; i < 5; i++) {
					Callers.answer(p, "stars", who.id());
				}
				ValleyVisit.check(p.getInventory().countItem(WoodlandItems.STAR_SHARD) == 0, "four lessons cost twelve shards");
				ValleyVisit.check(Goods.RECIPES.stream().filter(Goods.Recipe::ofStars).allMatch(r -> r.known(Valley.of(p))), "everything made of stars can be made");
			});
		}
		context.setScreen(() -> null);
		// the morning after, with nobody by, it goes on
		visit.stand(60.5, 80, 60.5, 0.0F, 0.0F);
		ValleyVisit.check(visit.server(p -> Caller.here(Valley.of(p.level()))) == who, who + " stays the day");
		visit.command("time set " + ((day * 2 + 1) * DAY + 1000));
		context.waitTicks(100);
		ValleyVisit.check(visit.server(p -> Caller.here(Valley.of(p.level()))) == null, who + " has gone on");
	}

	private void stars(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.command("time set " + (20 * DAY + 17000));
		visit.command("weather clear");
		visit.stand(0.5, 66, 24.5, 180.0F, -30.0F);
		context.waitTicks(40);
		visit.on(p -> {
			int sent = 0;
			for (int tries = 0; tries < 80 && sent < 3; tries++) {
				sent += Stars.drop(p) ? 1 : 0;
			}
			ValleyVisit.check(sent == 3, "stars come down on a clear night");
		});
		context.waitTicks(8);
		visit.photo("caller_stars");
		context.waitTicks(8);
		visit.photo("caller_stars_low");
		context.waitTicks(30);
		ValleyVisit.check(visit.server(p -> p.level().getEntitiesOfClass(WildEntity.class, p.getBoundingBox().inflate(40.0), w -> w.item().is(WoodlandItems.STAR_SHARD)).size())
			>= 3, "and lie in the grass");
	}

	private void hats(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.command("time set " + (22 * DAY + 6000));
		visit.command("fill -6 66 14 14 72 24 air");
		visit.command("fill -6 65 14 14 65 24 grass_block");
		int x = 0;
		for (String hat : WoodlandItems.HATS.keySet()) {
			visit.command("summon armor_stand " + (x * 1.5 - 1.0) + " 66 18 {Rotation:[" + (x % 2 == 0 ? 20 : -20) + "f,0f],NoGravity:1b,equipment:{head:{id:\"woodland:" + hat
				+ "\"},chest:{id:\"leather_chestplate\"}}}");
			x++;
		}
		visit.stand(4.3, 66, 23.0, 180.0F, 6.0F);
		context.waitTicks(20);
		visit.photo("caller_hats");
		visit.on(p -> {
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WoodlandItems.HATS.get("straw_hat")));
			p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
			ValleyVisit.check(p.getItemBySlot(EquipmentSlot.HEAD).is(WoodlandItems.HATS.get("straw_hat")), "a hat goes on the head");
		});
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		for (String hat : WoodlandItems.HATS.keySet()) {
			visit.on(p -> p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(WoodlandItems.HATS.get(hat))));
			context.waitTicks(6);
			visit.photo("hat_" + hat);
		}
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
	}
}
