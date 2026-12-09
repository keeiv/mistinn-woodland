package life.shizune.woodland.test;

import java.util.List;
import life.shizune.woodland.client.screen.DrawScreen;
import life.shizune.woodland.draw.ClothBlock;
import life.shizune.woodland.draw.Drawing;
import life.shizune.woodland.draw.EaselBlock;
import life.shizune.woodland.guest.Story;
import life.shizune.woodland.home.HomeBlock;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandBlocks;
import life.shizune.woodland.registry.WoodlandItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Drawing at the easel: a cloth keeps its picture on the floor, on the wall and when it is taken up again. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandDrawTest implements FabricClientGameTest {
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
			visit.stand(17.5, 66.0, -2.5, 180.0F, 20.0F);
			String art = art();
			visit.on(p -> {
				BlockPos at = p.blockPosition();
				p.level().setBlockAndUpdate(at.offset(3, 0, -2), Furniture.of("easel").defaultBlockState().setValue(HomeBlock.FACING, Direction.SOUTH));
				EaselBlock.drawn(p, art + "小月", 4);
			});
			ValleyVisit.check(visit.server(p -> p.getInventory().countItem(WoodlandBlocks.DRAWN_CLOTH.asItem()) == 0), "no cloth, no picture");
			visit.on(p -> {
				Story.give(p, new ItemStack(WoodlandItems.CLOTH, 12));
				EaselBlock.drawn(p, "x" + art.substring(1) + "壞掉的", 1);
			});
			ValleyVisit.check(visit.server(p -> p.getInventory().countItem(WoodlandItems.CLOTH) == 12), "only whole drawings are taken");
			visit.on(p -> EaselBlock.drawn(p, art + "小月", 9));
			ValleyVisit.check(visit.server(p -> p.getInventory().countItem(WoodlandBlocks.DRAWN_CLOTH.asItem()) == 9 && p.getInventory().countItem(WoodlandItems.CLOTH) == 3),
				"nine cloths are painted");
			visit.on(p -> {
				BlockPos at = p.blockPosition();
				for (int i = 0; i < 4; i++) {
					lay(p, at.offset(-i % 2 - 1, 0, -2 - i / 2), false);
				}
				for (int i = 0; i < 3; i++) {
					p.level().setBlockAndUpdate(at.offset(i - 1, 1, -5), Blocks.SPRUCE_PLANKS.defaultBlockState());
					lay(p, at.offset(i - 1, 1, -4), true);
				}
			});
			context.waitTicks(20);
			visit.photo("draw_cloths");
			ValleyVisit.check(visit.server(p -> {
				BlockPos at = p.blockPosition().offset(-1, 0, -2);
				List<ItemStack> drops = Block.getDrops(p.level().getBlockState(at), p.level(), at, p.level().getBlockEntity(at));
				Drawing kept = drops.size() == 1 ? drops.getFirst().get(Drawing.TYPE) : null;
				return kept != null && kept.cells().equals(art) && kept.title().equals("小月");
			}), "a cloth taken up still has its picture and its name");
			visit.on(p -> Show.to(p, Show.EASEL, art + "小月", List.of()));
			context.waitForScreen(DrawScreen.class);
			visit.photo("draw_easel");
			context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
			context.waitTicks(5);
			visit.photo("draw_slots");
			context.setScreen(() -> null);
		}
	}

	private static void lay(final ServerPlayer player, final BlockPos at, final boolean hung) {
		ItemStack cloth = player.getInventory().getNonEquipmentItems().stream().filter(s -> s.has(Drawing.TYPE)).findFirst().orElseThrow();
		player.level().setBlockAndUpdate(at, WoodlandBlocks.DRAWN_CLOTH.defaultBlockState().setValue(HomeBlock.FACING, Direction.SOUTH).setValue(ClothBlock.HUNG, hung));
		player.level().getBlockEntity(at).applyComponentsFromItemStack(cloth);
	}

	/** A yellow moon on a blue night, with a star in the upper left corner to tell which way up it is. */
	private static String art() {
		StringBuilder cells = new StringBuilder();
		for (int y = 0; y < Drawing.SIDE; y++) {
			for (int x = 0; x < Drawing.SIDE; x++) {
				boolean moon = Math.hypot(x - 8.5, y - 8.5) < 5.0 && Math.hypot(x - 11.0, y - 7.0) > 4.0;
				cells.append(x + y < 3 ? '1' : moon ? '7' : 'c');
			}
		}
		return cells.toString();
	}
}
