package life.shizune.woodland.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.WoodlandClient;
import life.shizune.woodland.client.notebook.NotebookScreen;
import life.shizune.woodland.client.screen.DrawScreen;
import life.shizune.woodland.client.screen.GestureScreen;
import life.shizune.woodland.client.screen.IsleScreen;
import life.shizune.woodland.draw.ClothEntity;
import life.shizune.woodland.draw.Drawing;
import life.shizune.woodland.draw.EaselBlock;
import life.shizune.woodland.guest.Goods;
import life.shizune.woodland.guest.Story;
import life.shizune.woodland.nature.Naming;
import life.shizune.woodland.nature.ShadowEntity;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.nature.WildEntity;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandBlocks;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Isle;
import life.shizune.woodland.world.Isles;
import life.shizune.woodland.world.Places;
import life.shizune.woodland.world.ValleyShape;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A day as somebody would spend it, with nothing put there for them: the raft comes by itself, an isle has things to
 * pick up, what is picked grows back, and at home an easel is made, set up, drawn at and its cloth laid down.
 */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandLifeTest implements FabricClientGameTest {
	private static final int G = ValleyShape.GROUND;
	private static final int PICKS = 10;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, false)) {
			visit.command("gamerule send_command_feedback false");
			raft(context, visit);
			isle(context, visit);
			picking(context, visit);
			home(context, visit);
			easel(context, visit);
		}
	}

	private static void use(final ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(8);
	}

	/** Moves the pointer to a row and clicks it. */
	static void press(final ClientGameTestContext context, final String words) {
		double[] at = context.computeOnClient(mc -> {
			AbstractButton row = mc.gui.screen().children().stream().filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast)
				.filter(b -> b.getMessage().equals(Component.translatable(words))).findFirst().orElseThrow();
			double scale = mc.getWindow().getGuiScale();
			return new double[] {(row.getX() + row.getWidth() / 2.0) * scale, (row.getY() + row.getHeight() / 2.0) * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	/** Turns to a spot, the way a head would. */
	private static void face(final ClientGameTestContext context, final ValleyVisit visit, final Vec3 at) {
		visit.on(p -> {
			Vec3 to = at.subtract(p.getEyePosition());
			p.connection.teleport(p.getX(), p.getY(), p.getZ(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, (float) -(Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG));
		});
		context.waitTicks(6);
	}

	private static void raft(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.stand(0.5, G + 1, -6.3, 180.0F, -22.0F);
		use(context);
		use(context);
		visit.on(p -> {
			for (Species species : Species.all()) {
				if (Valley.of(p.level()).many("name/") < 12) {
					Naming.write(p, new ItemStack(WoodlandItems.SPECIES.get(species.id())), Places.DESK);
				}
			}
		});
		ValleyVisit.check(visit.server(p -> Valley.of(p.level()).count(Isles.SITE.built()) == 0), "no raft yet");
		context.waitTicks(20 * 40);
		ValleyVisit.check(visit.server(p -> Valley.of(p.level()).count(Isles.SITE.built()) == 1), "the raft comes by itself after twelve words");
		visit.stand(17.5, G - 1, 11.5, 0.0F, 0.0F);
		face(context, visit, new Vec3(18.5, G - 0.5, 13.5));
		visit.photo("life_raft");
		use(context);
		context.waitForScreen(IsleScreen.class);
		press(context, "screen.woodland.isles.new");
		context.waitTicks(60);
		ValleyVisit.check(visit.server(p -> Isles.here(p.level())), "the bell takes one out");
	}

	private static void isle(final ClientGameTestContext context, final ValleyVisit visit) {
		Isle isle = new Isle(0);
		ValleyVisit.check(visit.server(p -> crate(p.level()).anyMatch(s -> s.is(WoodlandItems.PRESENT))), "something has washed up in the crate");
		visit.on(p -> p.connection.teleport(isle.x() + 0.5, isle.surface(isle.x(), 8) + 1.0, 8.5, 180.0F, 10.0F));
		context.waitTicks(20 * 45);
		List<String> about = visit.server(p -> p.level().getEntitiesOfClass(WildEntity.class, p.getBoundingBox().inflate(48.0)).stream().map(w -> Goods.id(w.item().getItem())).toList());
		Woodland.LOGGER.info("[woodland test] on the isle: {}", about);
		ValleyVisit.check(about.contains("woodland:sea_glass") || about.contains("woodland:driftwood"), "what the sea leaves lies about");
		ValleyVisit.check(about.contains("woodland:thimble_hermit") || about.contains("woodland:comet_shell"), "creatures of that isle are out");
		long shadows = visit.server(p -> (long) p.level().getEntitiesOfClass(ShadowEntity.class, p.getBoundingBox().inflate(48.0)).size());
		ValleyVisit.check(shadows > 0, "and shadows in the water");
		Vec3 lying = visit.server(p -> {
			// one that can be seen from where the player stands, since the isle's slopes hide some of them
			WildEntity wild = p.level().getEntitiesOfClass(WildEntity.class, p.getBoundingBox().inflate(48.0)).stream().filter(w -> w.move() == Species.Move.LIE)
				.filter(w -> p.level().clip(new ClipContext(w.position().add(0.0, 1.62, 1.4), w.position().add(0.0, 0.15, 0.0), ClipContext.Block.COLLIDER,
					ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS && p.level().noCollision(p, p.getBoundingBox().move(w.position().add(0.0, 0.0, 1.4).subtract(p.position()))))
				.findFirst().orElseThrow();
			p.connection.teleport(wild.getX(), wild.getY(), wild.getZ() + 1.4, 180.0F, 40.0F);
			return wild.position();
		});
		context.waitTicks(30);
		face(context, visit, lying.add(0.0, 0.15, 0.0));
		visit.photo("life_find");
		int before = visit.server(p -> things(p));
		use(context);
		ValleyVisit.check(visit.server(p -> things(p)) > before, "it can be picked up");
	}

	private static int things(final ServerPlayer player) {
		return player.getInventory().getNonEquipmentItems().stream().mapToInt(ItemStack::getCount).sum();
	}

	private static Stream<ItemStack> crate(final ServerLevel level) {
		Isle isle = new Isle(0);
		return BlockPos.betweenClosedStream(new BlockPos(isle.x() - 6, G - 2, 0), new BlockPos(isle.x() + 6, G + 4, 40)).map(level::getBlockEntity)
			.filter(Container.class::isInstance).flatMap(c -> IntStream.range(0, ((Container) c).getContainerSize()).mapToObj(((Container) c)::getItem));
	}

	/** Ten a day may come along, and the next time somebody lands they stand where they stood. */
	private static void picking(final ClientGameTestContext context, final ValleyVisit visit) {
		Isle isle = new Isle(0);
		List<BlockPos> plants = visit.server(p -> plants(p.level(), isle));
		ValleyVisit.check(plants.size() > PICKS, "there is enough growing here");
		long took = visit.server(p -> plants.stream().limit(PICKS + 3L).filter(p.gameMode::destroyBlock).count());
		ValleyVisit.check(took == PICKS, "ten plants a day come along, and no more");
		visit.command("time add 24000");
		visit.on(p -> {
			Vec3 raft = isle.landing();
			p.connection.teleport(raft.x, raft.y, raft.z, 180.0F, 0.0F);
			Isles.answer(p, "sail", "0");
		});
		context.waitTicks(40);
		ValleyVisit.check(visit.server(p -> plants(p.level(), isle).size()) == plants.size(), "they have grown back by the next day");
	}

	private static List<BlockPos> plants(final ServerLevel level, final Isle isle) {
		return BlockPos.betweenClosedStream(new BlockPos(isle.x() - 30, G - 2, -30), new BlockPos(isle.x() + 30, G + 14, 30))
			.filter(b -> level.getBlockState(b).getBlock() instanceof VegetationBlock && level.getFluidState(b).isEmpty()).map(BlockPos::immutable).toList();
	}

	private static void home(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.on(p -> Isles.answer(p, "sail", "home"));
		context.waitTicks(80);
		ValleyVisit.check(visit.server(p -> {
			ItemStack ray = new ItemStack(WoodlandItems.SPECIES.get("kite_ray"));
			Naming.write(p, ray, Places.DESK);
			return Valley.of(p.level()).has("name/kite_ray") && Goods.price(WoodlandItems.SPECIES.get("kite_ray")) > 0 && Goods.price(WoodlandItems.SEA_GLASS) > 0;
		}), "what was found out there has a word and a price at home");
		context.waitTicks(40);
		context.setScreen(() -> new NotebookScreen(NotebookScreen.Tab.WORDS));
		context.waitTicks(5);
		visit.photo("life_words");
		context.setScreen(() -> null);
	}

	private static void easel(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.on(p -> {
			p.getInventory().clearContent();
			Story.give(p, new ItemStack(WoodlandItems.BRANCH, 5));
			Story.give(p, new ItemStack(WoodlandItems.RIVER_CLAY, 1));
			Story.give(p, new ItemStack(WoodlandItems.DRY_REED, 1));
		});
		BlockPos bench = visit.server(p -> near(Places.COTTAGE, 24, 6, b -> p.level().getBlockState(b).is(WoodlandBlocks.WORKBENCH)).orElse(null));
		ValleyVisit.check(bench != null, "there is a workbench by the cottage");
		visit.on(p -> p.connection.teleport(bench.getX() + 0.5, bench.getY(), bench.getZ() + 1.8, 180.0F, 30.0F));
		context.waitTicks(20);
		context.runOnClient(mc -> {
			ClientPlayNetworking.send(new Ask("make", "woodland:easel", 1));
			ClientPlayNetworking.send(new Ask("make", "woodland:cloth", 1));
		});
		context.waitTicks(10);
		ValleyVisit.check(visit.server(p -> p.getInventory().countItem(Furniture.of("easel").asItem()) == 1 && p.getInventory().countItem(WoodlandItems.CLOTH) == 2),
			"an easel and cloth are made at the bench");
		hold(visit, Furniture.of("easel").asItem());
		visit.stand(17.5, G + 1, -2.5, 0.0F, 35.0F);
		use(context);
		BlockPos easel = visit.server(p -> near(p.blockPosition(), 5, 3, b -> p.level().getBlockState(b).getBlock() instanceof EaselBlock).orElse(null));
		ValleyVisit.check(easel != null, "it is set up by hand");
		hold(visit, Items.AIR);
		face(context, visit, Vec3.atCenterOf(easel));
		use(context);
		context.waitForScreen(DrawScreen.class);
		double scale = context.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
		int left = context.computeOnClient(mc -> (mc.getWindow().getGuiScaledWidth() - 308) / 2 + 12);
		int top = context.computeOnClient(mc -> (mc.getWindow().getGuiScaledHeight() - 206) / 2 + 20);
		for (int i = 2; i < 14; i++) {
			context.getInput().setCursorPos((left + i * 10 + 5) * scale, (top + i * 10 + 5) * scale);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTick();
		}
		visit.photo("life_draw");
		press(context, "screen.woodland.draw.one");
		context.waitTicks(10);
		ValleyVisit.check(visit.server(p -> p.getInventory().getNonEquipmentItems().stream().anyMatch(s -> s.has(Drawing.TYPE)
			&& s.get(Drawing.TYPE).cells().chars().filter(c -> c == '4').count() == 12)),
			"twelve dabs of the brush are on the cloth");
		hold(visit, WoodlandBlocks.DRAWN_CLOTH.asItem());
		visit.stand(17.5, G + 1, -2.5, 90.0F, 45.0F);
		context.waitTick();
		// what the hand is on when it lays the cloth down, to tell by if it does not
		String aim = context.computeOnClient(mc -> mc.hitResult instanceof EntityHitResult hit ? "entity " + hit.getEntity().getType() : String.valueOf(mc.hitResult == null ? null
			: mc.hitResult.getType()));
		use(context);
		ValleyVisit.check(visit.server(p -> near(p.blockPosition(), 5, 3, b -> p.level().getBlockEntity(b) instanceof ClothEntity cloth && cloth.drawing().cells().contains("4")).isPresent()),
			"and it lies on the ground with them (aimed at " + aim + ")");
		visit.photo("life_cloth");
		context.getInput().pressKey(WoodlandClient.GESTURES);
		context.waitForScreen(GestureScreen.class);
		context.getInput().pressKey(InputConstants.KEY_1);
		context.waitTicks(15);
		ValleyVisit.check(visit.server(p -> Valley.of(p).has("gesture/wave")), "two keys and one waves");
	}

	private static Optional<BlockPos> near(final BlockPos from, final int out, final int up, final Predicate<BlockPos> what) {
		return BlockPos.betweenClosedStream(from.offset(-out, -up, -out), from.offset(out, up, out)).filter(what).map(BlockPos::immutable).findFirst();
	}

	/** Takes something one already has into the hand. */
	private static void hold(final ValleyVisit visit, final Item item) {
		visit.on(p -> {
			p.getInventory().setSelectedSlot(8);
			for (int i = 0; i < 36; i++) {
				ItemStack stack = p.getInventory().getItem(i);
				if (i != 8 && stack.is(item)) {
					ItemStack had = p.getInventory().getItem(8);
					p.getInventory().setItem(8, stack);
					p.getInventory().setItem(i, had);
					return;
				}
			}
		});
	}
}
