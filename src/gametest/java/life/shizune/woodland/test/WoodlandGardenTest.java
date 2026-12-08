package life.shizune.woodland.test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.garden.BurrLeavesBlock;
import life.shizune.woodland.garden.FlowerBlock;
import life.shizune.woodland.garden.Glimmer;
import life.shizune.woodland.garden.Hue;
import life.shizune.woodland.garden.SproutBlock;
import life.shizune.woodland.garden.VegetableBlock;
import life.shizune.woodland.guest.Errands;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.Plants;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A garden: every flower and crop to look at, colours that mix, a harvest, something cooked, and a chestnut tree. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandGardenTest implements FabricClientGameTest {
	private static final int Y = 66;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		RandomSource dice = RandomSource.create(7L);
		Set<Hue> grown = EnumSet.of(Hue.WHITE, Hue.RED, Hue.YELLOW);
		for (int i = 0; i < 4000; i++) {
			List<Hue> have = List.copyOf(grown);
			grown.add(Hue.between(have.get(dice.nextInt(have.size())), have.get(dice.nextInt(have.size())), dice));
		}
		ValleyVisit.check(grown.size() == Hue.values().length, "every colour can be grown from the three the shop sells");
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.command("time set 6000");
			visit.command("fill -8 " + Y + " 14 14 " + (Y + 6) + " 24 air");
			visit.command("fill -8 " + (Y - 1) + " 14 14 " + (Y - 1) + " 24 grass_block");
			visit.on(p -> {
				int i = 0;
				for (Block flower : Plants.flowers()) {
					p.level().setBlockAndUpdate(new BlockPos(i % 8, Y, 15 + i / 8), flower.defaultBlockState());
					i++;
				}
				i = 0;
				for (String crop : Plants.CROPS) {
					for (int age = 0; age <= VegetableBlock.RIPE; age++) {
						p.level().setBlockAndUpdate(new BlockPos(i * 2, Y, 18 + age), Plants.vegetable(crop).defaultBlockState().setValue(VegetableBlock.AGE, age));
						p.level().setBlockAndUpdate(new BlockPos(i * 2 + 1, Y, 18 + age), Blocks.AIR.defaultBlockState());
					}
					i++;
				}
			});
			visit.stand(4.0, Y + 1, 24.5, 180.0F, 32.0F);
			visit.photo("garden_beds");
			BlockPos ripe = new BlockPos(0, Y, 18 + VegetableBlock.RIPE);
			visit.on(p -> p.level().getBlockState(ripe).useWithoutItem(p.level(), p, new BlockHitResult(Vec3.atCenterOf(ripe), Direction.UP, ripe, false)));
			ValleyVisit.check(visit.server(p -> p.level().getBlockState(ripe).getValue(VegetableBlock.AGE)) == 1, "a picked plant goes on growing");
			BlockPos alone = new BlockPos(-5, Y, 20);
			visit.on(p -> {
				p.level().setBlockAndUpdate(alone, Plants.flower(Hue.RED, "wickflower").defaultBlockState());
				p.level().setBlockAndUpdate(alone.east(), Plants.flower(Hue.WHITE, "wickflower").defaultBlockState());
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WoodlandItems.WATERING_CAN));
				WoodlandItems.WATERING_CAN.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(alone), Direction.UP, alone, false)));
			});
			visit.photo("garden_watered");
			ValleyVisit.check(visit.server(p -> p.level().getBlockState(alone.east()).getValue(FlowerBlock.WATERED)), "the can waters the neighbours too");
			visit.command("gamerule random_tick_speed 600");
			context.waitFor(mc -> BlockPos.betweenClosedStream(alone.offset(-2, -1, -2), alone.offset(2, 1, 2))
				.filter(p -> mc.level.getBlockState(p).getBlock() instanceof FlowerBlock).count() > 2, 2400);
			ValleyVisit.check(true, "a new one comes up beside them");
			visit.command("gamerule random_tick_speed 3");
			visit.on(p -> {
				BlockPos at = new BlockPos(11, Y, 19);
				ValleyVisit.check(SproutBlock.grow(p.level(), at, p.getRandom()), "a chestnut tree grows");
				BlockPos nuts = BlockPos.betweenClosedStream(at.offset(-2, 0, -2), at.offset(2, 5, 2)).map(BlockPos::immutable)
					.filter(b -> p.level().getBlockState(b).is(Plants.BURR_LEAVES) && p.level().getBlockState(b).getValue(BurrLeavesBlock.NUTS) == 2).findFirst().orElseThrow();
				int before = Valley.of(p).count(Valley.CHESTNUTS);
				p.level().getBlockState(nuts).useWithoutItem(p.level(), p, new BlockHitResult(Vec3.atCenterOf(nuts), Direction.UP, nuts, false));
				ValleyVisit.check(Valley.of(p).count(Valley.CHESTNUTS) == before + 10, "and bears chestnuts");
				p.level().setBlockAndUpdate(at.offset(2, 0, 2), Plants.CHESTNUT_SPROUT.defaultBlockState());
			});
			visit.stand(6.5, Y, 23.5, -125.0F, -5.0F);
			visit.photo("garden_tree");
			visit.on(p -> {
				p.level().setBlockAndUpdate(new BlockPos(5, Y, 22), Furniture.of("tea_stove").defaultBlockState());
				WoodlandItems.CROPS.values().forEach(c -> p.getInventory().add(new ItemStack(c, 6)));
				Errands.openStove(p);
			});
			context.waitTicks(10);
			visit.photo("garden_stove");
			context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("make", "woodland:rice_ball", 2)));
			context.waitTicks(10);
			ValleyVisit.check(visit.server(p -> p.getInventory().countItem(WoodlandItems.DISHES.get("rice_ball"))) == 2, "two rice balls are cooked");
			context.setScreen(() -> null);
			visit.on(p -> {
				ItemStack food = new ItemStack(WoodlandItems.DISHES.get("picnic_box"));
				food.finishUsingItem(p.level(), p);
				ValleyVisit.check(p.hasEffect(MobEffects.SPEED) && p.hasEffect(MobEffects.JUMP_BOOST), "a picnic does some good");
			});
			visit.on(p -> {
				Valley.change(p.level().getServer(), l -> l.with("glimmer", 0));
				BlockPos spot = null;
				for (int tries = 0; tries < 12 && spot == null; tries++) {
					spot = Glimmer.spot(p.level());
				}
				Woodland.LOGGER.info("[woodland test] today's patch is at {}", spot);
				if (spot != null) {
					p.connection.teleport(spot.getX() + 0.5, spot.getY(), spot.getZ() + 3.5, 180.0F, 35.0F);
				}
			});
			context.waitTicks(50);
			visit.photo("garden_glimmer");
		}
	}
}
