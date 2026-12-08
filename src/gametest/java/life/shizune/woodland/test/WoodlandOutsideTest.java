package life.shizune.woodland.test;

import java.util.List;
import java.util.Map;
import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What can be set up out of doors, umbrellas, and a snowball that comes back. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandOutsideTest implements FabricClientGameTest {
	private static final List<String> THINGS = List.of("lamp_post", "stone_lantern", "birdbath", "stone_frog", "scarecrow", "straw_hive", "log_pile", "planter", "parasol",
		"picnic_basket", "picnic_mat", "wind_vane", "fish_streamer", "kite", "snowman", "pumpkin_lamp", "fish_bowl");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.command("time set " + (35 * 24000 + 5000));
			visit.command("fill -8 66 14 14 72 24 air");
			visit.command("fill -8 65 14 14 65 24 grass_block");
			visit.on(p -> {
				for (int i = 0; i < THINGS.size(); i++) {
					p.level().setBlockAndUpdate(new BlockPos(-6 + i % 9 * 2, 66, i < 9 ? 15 : 18),
						Furniture.of(THINGS.get(i)).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
				}
			});
			visit.stand(-2.5, 67, 22.5, 180.0F, 14.0F);
			visit.photo("out_left");
			visit.stand(6.5, 67, 22.5, 180.0F, 14.0F);
			visit.photo("out_right");
			visit.command("time set " + (35 * 24000 + 16000));
			visit.stand(1.5, 67, 24.5, 180.0F, 10.0F);
			visit.photo("out_night");
			visit.command("time set " + (49 * 24000 + 5000));
			visit.stand(1.5, 66, 22.5, 180.0F, 5.0F);
			int turn = 0;
			for (Map.Entry<String, Item> umbrella : WoodlandItems.UMBRELLAS.entrySet()) {
				visit.on(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(umbrella.getValue())));
				context.waitTicks(10);
				if (turn == 0) {
					visit.photo("out_umbrella_own");
				}
				context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
				context.waitTicks(5);
				visit.photo("out_umbrella_" + turn++);
				context.runOnClient(mc -> mc.options.setCameraType(turnOf(umbrella.getKey())));
			}
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			visit.on(p -> p.connection.teleport(1.5, 90.0, 22.5, 180.0F, 5.0F));
			context.waitTicks(40);
			double high = visit.server(p -> p.getY());
			ValleyVisit.check(high > 80.0, "an umbrella lets one down slowly, still at " + high);
			visit.command("time set " + (49 * 24000 + 5000));
			visit.on(p -> {
				GuestEntity whorl = Rounds.find(GuestKind.WHORL);
				p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				p.connection.teleport(whorl.getX(), whorl.getY(), whorl.getZ() + 5.0, 180.0F, 5.0F);
				p.level().setBlockAndUpdate(new BlockPos(0, 66, 20), Blocks.SNOW.defaultBlockState());
				BlockPos snow = new BlockPos(0, 66, 20);
				UseBlockCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(snow), Direction.UP, snow, false));
				ValleyVisit.check(p.getInventory().countItem(Items.SNOWBALL) == 2, "snow can be picked up by the handful");
				whorl.hurtServer(p.level(), p.damageSources().thrown(new Snowball(p.level(), p, new ItemStack(Items.SNOWBALL)), p), 0.0F);
			});
			boolean back = false;
			for (int i = 0; i < 40 && !back; i++) {
				context.waitTicks(1);
				back = visit.server(p -> !p.level().getEntitiesOfClass(Snowball.class, p.getBoundingBox().inflate(12.0)).isEmpty());
			}
			ValleyVisit.check(back, "and one thrown at somebody comes back");
			visit.photo("out_snowball");
		}
	}

	private static CameraType turnOf(final String id) {
		return id.equals("umbrella_leaf") ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON;
	}
}
