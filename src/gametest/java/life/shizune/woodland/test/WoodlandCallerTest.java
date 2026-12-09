package life.shizune.woodland.test;

import java.util.Arrays;
import life.shizune.woodland.client.notebook.NotebookScreen;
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
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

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
			this.settle(context, visit);
			this.stars(context, visit);
			this.hats(context, visit);
		}
	}

	private void meet(final ClientGameTestContext context, final ValleyVisit visit, final Caller who, final int day) {
		visit.command("time set " + (day * 2 * DAY + 4000));
		visit.stand(5.5, 66, 2.5, -60.0F, 10.0F);
		context.waitFor(mc -> !mc.level.getEntitiesOfClass(CallerEntity.class, mc.player.getBoundingBox().inflate(20.0), c -> c.kind() == who).isEmpty(), 400);
		visit.on(p -> {
			CallerEntity caller = Callers.find(who);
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
				p.getInventory().add(new ItemStack(WoodlandItems.STAR_SHARD, 15));
				for (int i = 0; i < 6; i++) {
					Callers.answer(p, "stars", who.id());
				}
				ValleyVisit.check(p.getInventory().countItem(WoodlandItems.STAR_SHARD) == 0, "five lessons cost fifteen shards");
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

	/** Each is asked to stay, has its house built while nobody is by, and is at home in it; nobody passes through after that. */
	private void settle(final ClientGameTestContext context, final ValleyVisit visit) {
		int day = 12;
		for (Caller who : Caller.values()) {
			visit.command("time set " + (day * DAY + 4000));
			day += 2;
			visit.stand(5.5, 66, 2.5, -60.0F, 10.0F);
			context.waitFor(mc -> !mc.level.getEntitiesOfClass(CallerEntity.class, mc.player.getBoundingBox().inflate(20.0), c -> c.kind() == who).isEmpty(), 400);
			visit.on(p -> {
				CallerEntity caller = Callers.find(who);
				p.connection.teleport(caller.getX() - 2.6, caller.getY(), caller.getZ(), -90.0F, 8.0F);
				caller.snapTo(caller.getX(), caller.getY(), caller.getZ(), 90.0F, 0.0F);
				Callers.answer(p, "stay", who.id());
				ValleyVisit.check(!who.settled(Valley.of(p.level())), who + " is not asked after one tale");
				Callers.answer(p, "tale", who.id());
				Callers.talk(p, caller);
			});
			context.waitTicks(60);
			if (who == Caller.POCKET) {
				visit.photo("settle_ask");
			}
			visit.on(p -> Callers.answer(p, "stay", who.id()));
			context.waitTicks(10);
			context.setScreen(() -> null);
			ValleyVisit.check(visit.server(p -> who.settled(Valley.of(p.level())) && Valley.of(p.level()).count(who.nook().site.wanted()) == 1), who + " stays");
			if (who == Caller.POCKET) {
				context.waitTicks(5);
				visit.on(p -> Callers.answer(p, "trade", who.id()));
				context.setScreen(() -> null);
				// nobody near: the others put it up by themselves
				context.waitFor(mc -> Valley.of(mc.level).count(who.nook().site.built()) == 1, 1200);
				visit.photo("settle_built");
			} else {
				visit.on(p -> who.nook().site.rebuild(p.level(), 0, 1));
			}
			BlockPos door = who.nook().door();
			visit.on(p -> {
				Vec3 out = Vec3.atBottomCenterOf(door).subtract(Vec3.atBottomCenterOf(who.nook().site.middle())).multiply(1.0, 0.0, 1.0).normalize();
				Vec3 eye = clear(p, Vec3.atBottomCenterOf(door).add(0.0, 1.5, 0.0), out);
				Vec3 look = Vec3.atBottomCenterOf(door).subtract(eye);
				p.setGameMode(GameType.SPECTATOR);
				p.connection.teleport(eye.x, eye.y, eye.z, (float) Math.toDegrees(Math.atan2(-look.x, look.z)), 14.0F);
			});
			context.waitFor(mc -> !mc.level.getEntitiesOfClass(CallerEntity.class, new AABB(door).inflate(6.0), c -> c.kind() == who).isEmpty(), 400);
			context.waitTicks(60);
			visit.photo("settle_" + who.id());
			visit.on(p -> {
				p.setGameMode(GameType.SURVIVAL);
				CallerEntity caller = Callers.find(who);
				p.connection.teleport(caller.getX(), caller.getY(), caller.getZ(), 0.0F, 0.0F);
				Callers.answer(p, "tale", who.id());
				Callers.answer(p, "tale", who.id());
				ValleyVisit.check(Valley.of(p).count("told/" + who.id()) == 3, who + " has one tale more at home that day");
				Goods.Ware ware = who.wares.getFirst();
				int had = p.getInventory().countItem(ware.item());
				Callers.trade(p, who.id(), Goods.id(ware.item()), 1, true);
				ValleyVisit.check(p.getInventory().countItem(ware.item()) == had + ware.many(), who + " still has its wares");
				int chats = Valley.of(p).count("chat/" + who.id());
				ValleyVisit.check(chats == 0, who + " starts with a word about home");
				Callers.talk(p, caller);
			});
			context.waitTicks(40);
			visit.photo("settle_home_" + who.id());
			context.setScreen(() -> null);
		}
		ValleyVisit.check(visit.server(p -> p.level().getBlockState(Caller.TALLY.nook().door()).isAir() && p.level().getBlockState(Caller.TALLY.nook().door().above()).isAir()),
			"the way into the mound is clear");
		visit.command("time set " + (day * DAY + 4000));
		context.waitTicks(100);
		ValleyVisit.check(visit.server(p -> Caller.here(Valley.of(p.level())) == null), "nobody is left to pass through");
		visit.command("time set " + (day * DAY + 13500));
		visit.stand(0.5, 67.5, 19.5, 180.0F, 12.0F);
		context.waitTicks(200);
		ValleyVisit.check(visit.server(p -> Arrays.stream(Caller.values()).allMatch(c -> Callers.find(c) != null && Callers.find(c).distanceTo(p) < 24.0)), "all four come to the fire for tea");
		visit.photo("settle_tea");
		context.setScreen(() -> new NotebookScreen(NotebookScreen.Tab.MAP));
		context.waitTicks(5);
		visit.photo("settle_map");
		context.setScreen(() -> null);
	}

	/** Somewhere before a house from which its door can be seen, as far off as may be. */
	static Vec3 clear(final ServerPlayer player, final Vec3 door, final Vec3 out) {
		for (double far = 8.0; far > 2.0; far -= 0.5) {
			for (float turn : new float[] {0.5F, -0.5F, 0.25F, -0.25F, 0.8F, -0.8F, 0.0F}) {
				Vec3 eye = door.add(out.yRot(turn).scale(far)).add(0.0, 0.6, 0.0);
				if (player.level().clip(new ClipContext(eye.add(0.0, 1.6, 0.0), door, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS
					&& player.level().noCollision(AABB.ofSize(eye.add(0.0, 1.6, 0.0), 1.0, 1.0, 1.0))) {
					return eye;
				}
			}
		}
		return door;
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
