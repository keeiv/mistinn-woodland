package life.shizune.woodland.test;

import java.util.List;
import life.shizune.woodland.client.screen.MistlingScreen;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.MistlingEntity;
import life.shizune.woodland.guest.Mistlings;
import life.shizune.woodland.guest.NameDays;
import life.shizune.woodland.home.HumBlock;
import life.shizune.woodland.home.HumSeedBlock;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Hall;
import life.shizune.woodland.world.House;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;

/** The House of Shadows in its three forms, a lamp in a room, hum stones, wallpaper, the mistling and things for the back. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandHallTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.command("gamerule advance_time false");
			visit.command("time set 6000");
			visit.command("clear @a");
			this.hall(context, visit);
			this.mistling(context, visit);
			this.house(context, visit);
			this.stones(context, visit);
			this.backs(context, visit);
		}
	}

	private static void words(final ValleyVisit visit, final int many) {
		visit.on(p -> Valley.change(p.level().getServer(), l -> {
			Ledger next = l;
			for (Species species : Species.all().stream().limit(many).toList()) {
				next = next.with("name/" + species.id());
			}
			return next;
		}));
	}

	private void hall(final ClientGameTestContext context, final ValleyVisit visit) {
		words(visit, 12);
		visit.stand(3.5, 66.0, 10.0, 180.0F, 0.0F);
		context.waitFor(mc -> Hall.stage(Valley.of(mc.level)) == 1, 1600);
		ValleyVisit.check(true, "twelve words put up the House of Shadows by themselves");
		visit.stand(6.5, 66.0, -12.5, 170.0F, -4.0F);
		visit.photo("hall_day");
		visit.command("time set 15500");
		context.waitTicks(40);
		visit.photo("hall_night");
		visit.stand(3.5, 66.0, -22.5, 160.0F, -6.0F);
		visit.photo("hall_in");
		words(visit, 40);
		visit.on(p -> Hall.SITE.rebuild(p.level(), 1, 2));
		visit.photo("hall_in2");
		words(visit, 84);
		visit.on(p -> Hall.SITE.rebuild(p.level(), 2, 3));
		visit.stand(3.5, 66.0, -22.5, 200.0F, -8.0F);
		visit.photo("hall_in3");
		visit.stand(6.5, 66.0, -12.5, 170.0F, -4.0F);
		visit.photo("hall_three");
		visit.command("gamemode spectator @a");
		visit.stand(16.5, 80.0, -8.5, 140.0F, 32.0F);
		visit.photo("hall_back");
		visit.command("gamemode survival @a");
	}

	private void mistling(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.command("time set 6000");
		visit.stand(19.0, 66.0, -3.5, 180.0F, 14.0F);
		context.waitTicks(80);
		visit.photo("mist_door");
		visit.on(p -> {
			MistlingEntity there = Mistlings.find(p);
			ValleyVisit.check(there != null, "a mistling waits by the door");
			there.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO);
			ValleyVisit.check(!Valley.of(p).has(Mistlings.OURS), "it wants something sweet first");
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WoodlandItems.MIST_CANDY));
			there.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO);
			ValleyVisit.check(Valley.of(p).has(Mistlings.OURS) && p.getMainHandItem().isEmpty(), "and then it is ours");
			there.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO);
		});
		context.waitForScreen(MistlingScreen.class);
		visit.photo("mist_name");
		context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("mistname", "阿霧", 1)));
		context.setScreen(() -> null);
		context.waitTicks(10);
		ValleyVisit.check(visit.server(p -> Mistlings.name(Valley.of(p)).equals("阿霧") && Mistlings.find(p).getCustomName().getString().equals("阿霧")), "it takes the name it is given");
		visit.stand(8.5, 66.0, -2.5, 120.0F, 10.0F);
		context.waitTicks(60);
		ValleyVisit.check(visit.server(p -> Mistlings.find(p).distanceTo(p) < 3.0F), "and comes along");
		visit.on(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WoodlandItems.DISHES.get("bean_soup"))));
		visit.on(p -> Mistlings.find(p).interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO));
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		visit.photo("mist_along");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("miststay", "", 1)));
		context.waitTicks(20);
		ValleyVisit.check(visit.server(p -> Valley.of(p).has(Mistlings.STAYS)), "it keeps the house when it is asked to");
	}

	private void house(final ClientGameTestContext context, final ValleyVisit visit) {
		for (int paper = 1; paper <= 8; paper++) {
			int code = House.with(5, 4, paper);
			int from = paper == 1 ? 0 : House.with(5, 4, paper - 1);
			visit.on(p -> House.SITE.rebuild(p.level(), from, code));
			visit.stand(19.0, 67.0, -11.8, 128.0F, 6.0F);
			visit.photo("paper_" + paper);
		}
		visit.stand(17.5, 66.0, -1.5, 180.0F, -10.0F);
		visit.photo("paper_out");
		visit.on(p -> {
			p.level().setBlockAndUpdate(new BlockPos(17, 67, -13), Furniture.of("shadow_lamp").defaultBlockState());
		});
		visit.command("time set 15500");
		visit.stand(19.0, 67.0, -11.8, 128.0F, 6.0F);
		visit.photo("lamp_room");
		visit.on(p -> Show.to(p, Show.HOUSE, "", List.of()));
		context.waitTicks(10);
		visit.photo("paper_page");
		context.setScreen(() -> null);
	}

	private void stones(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.command("time set 6000");
		visit.command("fill -2 66 15 8 70 21 air");
		visit.command("fill -2 65 15 8 65 21 grass_block");
		visit.on(p -> {
			int x = -1;
			for (HumBlock.Part part : HumBlock.Part.values()) {
				p.level().setBlockAndUpdate(new BlockPos(x, 66, 17), Furniture.of(part.id()).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
				x++;
			}
			p.level().setBlockAndUpdate(new BlockPos(x + 1, 66, 17), Furniture.of("hum_seed").defaultBlockState().setValue(HumSeedBlock.WATERED, true));
		});
		visit.stand(2.0, 66.0, 19.6, 180.0F, 34.0F);
		context.waitTicks(80);
		visit.photo("hum_stones");
		visit.on(p -> {
			BlockPos seed = new BlockPos(6, 66, 17);
			p.level().getBlockState(seed).tick(p.level(), seed, p.getRandom());
			ValleyVisit.check(p.level().getBlockState(seed).getBlock() instanceof HumBlock, "a watered pebble wakes up");
		});
	}

	private void backs(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.on(p -> Valley.change(p, l -> l.with(Mistlings.STAYS)));
		for (String id : WoodlandItems.BACKS.keySet()) {
			visit.on(p -> p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(WoodlandItems.BACKS.get(id))));
			visit.stand(2.0, 66.0, 22.0, 215.0F, 8.0F);
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.runOnClient(mc -> mc.player.yBodyRot = 180.0F);
			visit.photo("wear_" + id);
		}
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		visit.on(p -> {
			Valley.change(p, l -> l.with("friend/burr", 6).with("cake/burr", 0));
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WoodlandItems.DISHES.get("birthday_cake")));
		});
		visit.command("time add 20d");
		visit.stand(-14.5, 66.0, 10.5, 0.0F, 0.0F);
		context.waitTicks(100);
		ValleyVisit.check(visit.server(p -> NameDays.open(p.level(), Valley.of(p), GuestKind.BURR)), "a name day waits for its cake");
		context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("gift", "burr", 1)));
		context.waitTicks(20);
		visit.photo("name_day");
		ValleyVisit.check(visit.server(p -> Valley.of(p).count("cakes") == 1 && p.getInventory().countItem(WoodlandItems.PRESENT) == 1), "and gives half of it back with a present");
		context.setScreen(() -> null);
	}
}
