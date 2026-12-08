package life.shizune.woodland.test;

import java.util.HashMap;
import java.util.Map;
import life.shizune.woodland.client.notebook.NotebookScreen;
import life.shizune.woodland.guest.Homestead;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.House;
import life.shizune.woodland.world.Keepsafe;
import life.shizune.woodland.world.Store;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** The house from one room to seven with somebody's things in it: nothing of theirs is lost, and the account adds up. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandHouseTest implements FabricClientGameTest {
	private static final AABB PLOT = new AABB(8, 55, -30, 34, 90, -4);

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.stand(-14.5, 66.0, 10.5, 0.0F, 0.0F);
			visit.on(WoodlandHouseTest::furnish);
			Map<Item, Integer> before = visit.server(WoodlandHouseTest::things);
			this.account(context, visit);
			for (int stage = 0; stage <= House.MOST; stage++) {
				int to = stage;
				if (stage > 0) {
					visit.on(p -> House.SITE.rebuild(p.level(), to - 1, to));
					Map<Item, Integer> after = visit.server(WoodlandHouseTest::things);
					ValleyVisit.check(before.entrySet().stream().allMatch(e -> after.getOrDefault(e.getKey(), 0) >= e.getValue()), "stage " + to + " keeps " + before + ", has " + after);
					ValleyVisit.check(visit.server(p -> p.level().getEntitiesOfClass(ItemEntity.class, PLOT).isEmpty()), "and leaves nothing lying about");
				}
				visit.command("gamemode spectator @a");
				visit.stand(30.5, 78.0, 4.5, 143.0F, 28.0F);
				visit.photo("house_" + stage);
			}
			this.inside(visit);
			visit.on(p -> House.SITE.rebuild(p.level(), House.MOST, looks()));
			visit.stand(30.5, 78.0, 4.5, 143.0F, 28.0F);
			visit.photo("house_restyled");
			visit.stand(16.5, 80.0, -36.5, 0.0F, 25.0F);
			visit.photo("house_north");
			for (int stage = 0; stage <= 3; stage++) {
				int to = stage;
				if (stage > 0) {
					visit.on(p -> Store.SITE.rebuild(p.level(), to - 1, to));
				}
				visit.stand(-8.5, 71.0, 2.5, 25.0F, 20.0F);
				visit.photo("shop_" + stage);
			}
			visit.stand(-14.5, 66.5, 12.5, 0.0F, 5.0F);
			visit.photo("shop_inside");
		}
	}

	private static int looks() {
		return House.with(House.with(House.with(House.MOST, 0, 1), 1, 4), 2, 4);
	}

	/** Somebody's things, in the places that later have to give way: outside, against the old walls, on them. */
	private static void furnish(final ServerPlayer player) {
		ServerLevel level = player.level();
		put(level, new BlockPos(16, 66, -18), Blocks.CHEST);
		((Container) level.getBlockEntity(new BlockPos(16, 66, -18))).setItem(3, new ItemStack(Items.DIAMOND, 7));
		put(level, new BlockPos(20, 67, -12), Blocks.CRAFTING_TABLE);
		put(level, new BlockPos(17, 67, -14), Blocks.ANVIL);
		put(level, new BlockPos(24, 66, -20), Blocks.JUKEBOX);
		put(level, new BlockPos(18, 69, -14), Blocks.GLOWSTONE);
	}

	private static void put(final ServerLevel level, final BlockPos pos, final net.minecraft.world.level.block.Block block) {
		level.setBlockAndUpdate(pos, block.defaultBlockState());
		Keepsafe.mark(level, pos, true);
	}

	/** Everything people own in and round the house: set down, put away, or lying about. */
	private static Map<Item, Integer> things(final ServerPlayer player) {
		ServerLevel level = player.level();
		Map<Item, Integer> all = new HashMap<>();
		for (BlockPos pos : BlockPos.betweenClosed(8, 55, -30, 34, 90, -4)) {
			if (Keepsafe.placed(level, pos)) {
				all.merge(level.getBlockState(pos).getBlock().asItem(), 1, Integer::sum);
			}
			if (level.getBlockEntity(pos) instanceof Container container) {
				for (ItemStack stack : container) {
					all.merge(stack.getItem(), stack.getCount(), Integer::sum);
				}
			}
		}
		level.getEntitiesOfClass(ItemEntity.class, PLOT).forEach(e -> all.merge(e.getItem().getItem(), e.getItem().getCount(), Integer::sum));
		all.merge(Items.PAINTING, level.getEntitiesOfClass(HangingEntity.class, PLOT).size(), Integer::sum);
		all.keySet().removeIf(item -> item == Items.AIR || item == Items.BED.blue());
		return all;
	}

	/** An order is owed for, paid in pieces, and nothing more can be ordered meanwhile. */
	private void account(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.on(p -> Valley.pay(p, 1000 - Valley.of(p).count(Valley.CHESTNUTS)));
		ask(context, "build", 1);
		ValleyVisit.check(visit.server(p -> Valley.of(p.level()).count(Homestead.OWED)) == House.price(0), "the big room is owed for");
		ask(context, "build", 1);
		ValleyVisit.check(visit.server(p -> Valley.of(p.level()).count(House.SITE.wanted())) == 1, "one thing at a time");
		ask(context, "pay", 150);
		ValleyVisit.check(visit.server(p -> Valley.of(p.level()).count(Homestead.OWED)) == House.price(0) - 150, "some of it is paid");
		for (String language : new String[] {"en_gb", "ja_jp", "zh_tw"}) {
			WoodlandPhotoTest.speak(context, language);
			context.setScreen(() -> new NotebookScreen(NotebookScreen.Tab.HOME));
			context.waitTicks(5);
			visit.photo("screen_home_" + language);
		}
		context.setScreen(() -> null);
		ask(context, "pay", 100000);
		ValleyVisit.check(visit.server(p -> Valley.of(p).count(Valley.CHESTNUTS)) == 1000 - House.price(0), "nobody pays more than is owed");
		ask(context, "pay", -50);
		ValleyVisit.check(visit.server(p -> Valley.of(p).count(Valley.CHESTNUTS)) == 1000 - House.price(0), "and nobody is paid by it");
		context.setScreen(() -> null);
		visit.on(p -> Valley.change(p.level().getServer(), l -> l.with(House.SITE.wanted(), 0)));
	}

	private void inside(final ValleyVisit visit) {
		visit.stand(17.5, 67.0, -10.8, 160.0F, 8.0F);
		visit.photo("house_in_main");
		visit.stand(17.5, 67.0, -17.0, 180.0F, 12.0F);
		visit.photo("house_in_back");
		visit.stand(24.0, 67.0, -17.5, 160.0F, 10.0F);
		visit.photo("house_in_glass");
		visit.stand(15.5, 71.0, -15.5, -45.0F, 15.0F);
		visit.photo("house_in_up");
		visit.stand(15.0, 63.2, -12.0, 200.0F, 5.0F);
		visit.photo("house_in_cellar");
	}

	private static void ask(final ClientGameTestContext context, final String what, final int many) {
		context.runOnClient(mc -> ClientPlayNetworking.send(new Ask(what, "", many)));
		context.waitTicks(10);
	}
}
