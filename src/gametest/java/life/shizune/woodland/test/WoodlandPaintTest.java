package life.shizune.woodland.test;

import java.util.List;
import life.shizune.woodland.garden.FlowerBlock;
import life.shizune.woodland.garden.Hue;
import life.shizune.woodland.home.HomeBlock;
import life.shizune.woodland.home.Paint;
import life.shizune.woodland.nature.WildEntity;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Takes colours off flowers into the paint box, paints a room full of furniture, and picks a painted piece up again. */
public class WoodlandPaintTest implements FabricClientGameTest {
	private static final BlockPos ROW = new BlockPos(-6, 66, 16);

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("time set 4000");
			visit.stand(0.5, 66, 20.5, 180.0F, 20.0F);
			visit.on(p -> {
				ServerLevel level = p.level();
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WoodlandItems.PAINT_BOX));
				BlockPos table = ROW.south(4);
				level.setBlockAndUpdate(table, Furniture.of("pale_table").defaultBlockState());
				use(p, table);
				ValleyVisit.check(paint(level, table) == Paint.PLAIN, "an empty box paints nothing");
				BlockPos bed = table.east();
				// something resting on the flower would be picked up first
				level.getEntitiesOfClass(WildEntity.class, new AABB(bed).inflate(8.0)).forEach(WildEntity::discard);
				for (Hue hue : Hue.values()) {
					level.setBlockAndUpdate(bed.below(), Blocks.GRASS_BLOCK.defaultBlockState());
					level.setBlockAndUpdate(bed, flower(hue));
					use(p, bed);
					ValleyVisit.check(level.getBlockState(bed).getBlock() instanceof FlowerBlock, "the flower is left be");
				}
				level.setBlockAndUpdate(bed, Blocks.OAK_LEAVES.defaultBlockState());
				use(p, bed);
				level.removeBlock(bed, false);
				ValleyVisit.check(Valley.of(p).many(Paint.KNOWN) == Paint.values().length - 1, "every colour is in the box");
				for (int i = 1; i < Paint.values().length; i++) {
					use(p, table);
					ValleyVisit.check(paint(level, table) == Paint.values()[i], "the colours come one after another");
				}
				List<ItemStack> drops = Block.getDrops(level.getBlockState(table), level, table, null);
				ValleyVisit.check(drops.size() == 1 && drops.getFirst().get(DataComponents.BLOCK_STATE).get(HomeBlock.PAINT) == Paint.LEAF, "a painted table stays painted in the hand");
				use(p, table);
				ValleyVisit.check(Block.getDrops(level.getBlockState(table), level, table, null).getFirst().getComponentsPatch().isEmpty(), "a plain one is like any other");
				level.removeBlock(table, false);
				List<String> things = List.of("rust_armchair", "wardrobe", "rug_round", "tall_bookcase", "rattan_chair", "paper_lamp", "mushroom_stool", "writing_desk", "tea_stove",
					"parasol", "clay_vase", "curio_cabinet");
				for (int i = 0; i < things.size(); i++) {
					for (int row = 0; row < 3; row++) {
						Paint paint = Paint.values()[(i + row * 3) % Paint.values().length];
						level.setBlockAndUpdate(ROW.offset(i, 0, -row * 2), Furniture.of(things.get((i + row * 5) % things.size())).defaultBlockState()
							.setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH).setValue(HomeBlock.PAINT, paint));
					}
					p.getInventory().setItem(i % 9, painted(things.get(i), Paint.values()[1 + i % 9]));
				}
			});
			context.waitTicks(40);
			visit.photo("paint_room");
			visit.stand(-3.5, 66, 18.5, 180.0F, 15.0F);
			visit.photo("paint_near");
		}
	}

	private static ItemStack painted(final String id, final Paint paint) {
		ItemStack stack = new ItemStack(Furniture.of(id));
		stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(HomeBlock.PAINT, paint));
		return stack;
	}

	private static BlockState flower(final Hue hue) {
		return BuiltInRegistries.BLOCK.stream().filter(b -> b instanceof FlowerBlock flower && flower.hue() == hue).findFirst().orElseThrow().defaultBlockState();
	}

	private static Paint paint(final ServerLevel level, final BlockPos pos) {
		return level.getBlockState(pos).getValue(HomeBlock.PAINT);
	}

	private static void use(final ServerPlayer player, final BlockPos pos) {
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
		player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
	}
}
