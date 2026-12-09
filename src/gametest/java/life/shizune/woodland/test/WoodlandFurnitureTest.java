package life.shizune.woodland.test;

import java.util.List;
import life.shizune.woodland.guest.Goods;
import life.shizune.woodland.home.DisplayEntity;
import life.shizune.woodland.home.HomeBlock;
import life.shizune.woodland.home.SeatEntity;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Every piece of furniture set out in rows on the lawn to be looked at, and the ones that do something made to do it. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandFurnitureTest implements FabricClientGameTest {
	private static final int ROW = 8;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamemode creative @a");
			visit.command("time set 6000");
			List<Block> all = Furniture.all();
			BlockPos corner = visit.server(p -> new BlockPos(-8, 130, 8));
			visit.stand(0.5, 132.0, 20.5, 180.0F, 20.0F);
			int rows = (all.size() + ROW - 1) / ROW;
			visit.on(p -> {
				for (int i = 0; i < rows * ROW; i++) {
					BlockPos at = corner.offset(i % ROW * 2, i / ROW * 2, -(i / ROW) * 3);
					for (BlockPos wall : BlockPos.betweenClosed(at.offset(0, -1, -1), at.offset(1, 1, -1))) {
						p.level().setBlockAndUpdate(wall, Blocks.CALCITE.defaultBlockState());
					}
					for (BlockPos floor : BlockPos.betweenClosed(at.offset(0, -1, 0), at.offset(1, -1, 1))) {
						p.level().setBlockAndUpdate(floor, Blocks.STRIPPED_OAK_WOOD.defaultBlockState());
					}
					if (i < all.size()) {
						p.level().setBlockAndUpdate(at, all.get(i).defaultBlockState().trySetValue(HomeBlock.FACING, Direction.SOUTH));
					}
				}
			});
			visit.command("gamemode spectator @a");
			context.runOnClient(mc -> mc.gui.hud.toggle());
			for (int row = 0; row < rows; row++) {
				visit.stand(corner.getX() + 4.0, corner.getY() + row * 2 + 0.6, corner.getZ() - row * 3 + 5.2, 180.0F, 18.0F);
				visit.photo("furniture_" + row + "a");
				visit.stand(corner.getX() + 12.0, corner.getY() + row * 2 + 0.6, corner.getZ() - row * 3 + 5.2, 180.0F, 18.0F);
				visit.photo("furniture_" + row + "b");
			}
			visit.command("gamemode creative @a");
			BlockPos seat = place(visit, "rattan_chair", new BlockPos(-6, 130, 11));
			use(visit, seat);
			ValleyVisit.check(visit.server(p -> p.getVehicle() instanceof SeatEntity), "somebody sits down");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(10);
			visit.photo("furniture_sitting");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			visit.on(ServerPlayer::stopRiding);
			context.waitTicks(5);
			ValleyVisit.check(visit.server(p -> p.level().getEntitiesOfClass(SeatEntity.class, p.getBoundingBox().inflate(8.0)).isEmpty()), "the seat is free again");
			BlockPos lamp = place(visit, "paper_lamp", new BlockPos(-4, 130, 11));
			use(visit, lamp);
			ValleyVisit.check(visit.server(p -> p.level().getBlockState(lamp).getLightEmission()) == 0, "a lamp goes out");
			use(visit, lamp);
			ValleyVisit.check(visit.server(p -> p.level().getBlockState(lamp).getLightEmission()) > 0, "and is lit again");
			BlockPos stand = place(visit, "glass_case", new BlockPos(-2, 130, 11));
			BlockPos table = place(visit, "display_table", new BlockPos(0, 130, 11));
			for (BlockPos pos : List.of(stand, table)) {
				visit.on(p -> {
					ItemStack held = new ItemStack(WoodlandItems.SPECIES.values().iterator().next());
					p.level().getBlockState(pos).useItemOn(held, p.level(), p, InteractionHand.MAIN_HAND, hit(pos));
				});
			}
			ValleyVisit.check(visit.server(p -> p.level().getBlockEntity(stand) instanceof DisplayEntity d && !d.shown().isEmpty()), "a stand shows a thing");
			visit.stand(-0.5, 130.0, 13.5, 180.0F, 30.0F);
			visit.photo("furniture_stands");
			use(visit, stand);
			ValleyVisit.check(visit.server(p -> p.level().getBlockEntity(stand) instanceof DisplayEntity d && d.shown().isEmpty()), "and gives it back");
			BlockPos cupboard = place(visit, "wardrobe", new BlockPos(2, 130, 11));
			use(visit, cupboard);
			ValleyVisit.check(visit.server(p -> p.containerMenu instanceof ChestMenu), "a wardrobe opens");
			context.waitTicks(5);
			visit.photo("furniture_wardrobe");
			visit.on(ServerPlayer::closeContainer);
			for (String charm : List.of("brass_clock", "telescope", "music_box", "rain_drum")) {
				use(visit, place(visit, charm, new BlockPos(4, 130, 11)));
				context.waitTicks(5);
				visit.photo("furniture_" + charm);
			}
			visit.on(p -> {
				Ledger nothing = Ledger.EMPTY;
				long found = Goods.RECIPES.stream().filter(r -> !r.known(nothing)).count();
				ValleyVisit.check(found > 10, "some things have to be found out before they can be made: " + found);
			});
		}
	}

	private static BlockPos place(final ValleyVisit visit, final String id, final BlockPos pos) {
		visit.on(p -> {
			p.level().setBlockAndUpdate(pos.below(), Blocks.STRIPPED_OAK_WOOD.defaultBlockState());
			p.level().setBlockAndUpdate(pos, Furniture.of(id).defaultBlockState().setValue(HomeBlock.FACING, Direction.SOUTH));
		});
		return pos;
	}

	private static void use(final ValleyVisit visit, final BlockPos pos) {
		visit.on(p -> p.level().getBlockState(pos).useWithoutItem(p.level(), p, hit(pos)));
	}

	private static BlockHitResult hit(final BlockPos pos) {
		return new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
	}
}
