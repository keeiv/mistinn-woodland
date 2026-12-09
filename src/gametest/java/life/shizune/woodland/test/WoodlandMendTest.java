package life.shizune.woodland.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Set;
import java.util.stream.Stream;
import life.shizune.woodland.client.screen.BellTuneScreen;
import life.shizune.woodland.guest.BellTune;
import life.shizune.woodland.guest.Errands;
import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Mending;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.guest.Story;
import life.shizune.woodland.guest.Talk;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.nature.WildEntity;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Isle;
import life.shizune.woodland.world.Isles;
import life.shizune.woodland.world.ValleyShape;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Shards come out of loose earth and are put together over the fire; the sea floor has things of its own; the bell learns a tune. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandMendTest implements FabricClientGameTest {
	private static final int G = ValleyShape.GROUND;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.command("time set 4000");
			dig(context, visit);
			mend(context, visit);
			bell(context, visit);
			dive(context, visit);
		}
	}

	private static void dig(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.stand(8.5, G + 1, 12.5, 180.0F, 30.0F);
		for (int i = 0; i < 60 && !visit.server(p -> earth(p).findFirst().isPresent()); i++) {
			context.waitTicks(20);
		}
		Vec3 at = visit.server(p -> {
			WildEntity patch = earth(p).findFirst().orElseThrow(() -> new AssertionError("no loose earth came up"));
			p.getInventory().clearContent();
			// in the thick of it, where the grass is in the way
			p.level().setBlockAndUpdate(patch.blockPosition(), Blocks.SHORT_GRASS.defaultBlockState());
			p.connection.teleport(patch.getX(), patch.getY(), patch.getZ() + 1.3, 180.0F, 48.0F);
			return patch.position();
		});
		context.waitTicks(20);
		visit.photo("mend_earth");
		for (int i = 0; i < 3; i++) {
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(6);
		}
		ValleyVisit.check(visit.server(p -> p.getInventory().countItem(WoodlandItems.SHARD)) == 1, "three presses bring up a shard at " + at);
	}

	private static Stream<WildEntity> earth(final ServerPlayer player) {
		return player.level().getEntitiesOfClass(WildEntity.class, player.getBoundingBox().inflate(40.0)).stream().filter(w -> w.item().is(WoodlandItems.LOOSE_EARTH));
	}

	private static void mend(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.on(p -> {
			GuestEntity kettle = Rounds.find(GuestKind.KETTLE);
			p.connection.teleport(kettle.getX(), kettle.getY(), kettle.getZ() + 2.5, 180.0F, 10.0F);
			Story.give(p, new ItemStack(WoodlandItems.SHARD, Mending.SHARDS * Mending.THINGS.size()));
		});
		context.waitTicks(30);
		visit.on(p -> Errands.talk(p, Rounds.find(GuestKind.KETTLE)));
		context.waitTicks(20);
		for (int i = 0; i < 12 && context.computeOnClient(mc -> mc.gui.screen().children().stream().noneMatch(AbstractButton.class::isInstance)); i++) {
			context.getInput().pressKey(InputConstants.KEY_SPACE);
			context.waitTicks(5);
		}
		visit.photo("mend_ask");
		WoodlandLifeTest.press(context, "option.woodland.mend");
		context.waitTicks(10);
		ValleyVisit.check(visit.server(p -> Valley.of(p).many("mended/")) == 1, "the row under the first greeting mends one");
		for (int i = 1; i < Mending.THINGS.size(); i++) {
			context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("mend", "kettle", 1)));
			context.waitTicks(5);
		}
		context.waitTicks(50);
		visit.photo("mend_done");
		context.setScreen(() -> null);
		visit.on(p -> {
			for (int i = 0; i < 60; i++) {
				Talk.pick(p, GuestKind.WHORL);
			}
		});
		ValleyVisit.check(visit.server(p -> Valley.of(p).count("heard/whorl.five_10") > 0), "somebody speaks of the mended cracks");
		ValleyVisit.check(visit.server(p -> Mending.THINGS.stream().allMatch(t -> p.getInventory().countItem(Furniture.of(t).asItem()) == 1)), "twelve goes make twelve different things");
		visit.on(p -> {
			for (int i = 0; i < Mending.THINGS.size(); i++) {
				BlockPos at = new BlockPos(14 + i % 6, G + 1 + i / 6, -1 - i / 6);
				p.level().setBlockAndUpdate(at.below(), Blocks.SPRUCE_PLANKS.defaultBlockState());
				p.level().setBlockAndUpdate(at, Furniture.of(Mending.THINGS.get(i)).defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
			}
		});
		visit.stand(17.0, G + 1, 2.2, 180.0F, 22.0F);
		visit.photo("mend_things");
		visit.stand(15.0, G + 1, 1.1, 180.0F, 32.0F);
		visit.photo("mend_things_left");
		visit.stand(19.0, G + 1, 1.1, 180.0F, 32.0F);
		visit.photo("mend_things_right");
	}

	private static void bell(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.on(p -> {
			p.getInventory().clearContent();
			p.getInventory().setSelectedSlot(0);
			p.getInventory().setItem(0, new ItemStack(WoodlandItems.BELL_SCORE));
		});
		visit.stand(0.5, G + 1, -6.3, 180.0F, -22.0F);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(BellTuneScreen.class);
		context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("belltune", "0-2431-0", 1)));
		context.waitTicks(10);
		context.setScreen(() -> new BellTuneScreen("0-2431-0"));
		context.waitTicks(3);
		visit.photo("mend_bell");
		context.setScreen(() -> null);
		ValleyVisit.check(visit.server(p -> BellTune.of(Valley.of(p.level()))).equals("0-2431-0"), "the bell keeps its tune");
		for (int i = 0; i < 100 && visit.server(p -> BellTune.sings()); i++) {
			context.waitTicks(2);
		}
		visit.command("time set 5990");
		context.waitTicks(10);
		ValleyVisit.check(!visit.server(p -> BellTune.sings()), "a little before noon it is quiet");
		for (int i = 0; i < 200 && !visit.server(p -> BellTune.sings()); i++) {
			context.waitTicks(2);
		}
		ValleyVisit.check(visit.server(p -> BellTune.sings()), "at noon it sings by itself");
	}

	private static void dive(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.on(p -> {
			Valley.change(p.level().getServer(), l -> l.with(Isles.FOUND, 1));
			Isle isle = new Isle(0);
			ServerLevel sea = Isles.sea(p.level().getServer());
			p.teleportTo(sea, isle.x() + 0.5, isle.surface(isle.x(), 8) + 1.0, 8.5, Set.of(), 180.0F, 10.0F, true);
		});
		context.waitTicks(20 * 40);
		Vec3 down = visit.server(p -> p.level().getEntitiesOfClass(WildEntity.class, p.getBoundingBox().inflate(48.0)).stream().filter(w -> w.move() == Species.Move.SUNK)
			.findFirst().orElseThrow(() -> new AssertionError("nothing on the sea floor")).position());
		visit.on(p -> {
			p.setNoGravity(true);
			p.connection.teleport(down.x, ValleyShape.WATER + 2.5, down.z + 3.0, 180.0F, 45.0F);
		});
		context.waitTicks(40);
		visit.photo("mend_above");
		visit.on(p -> p.connection.teleport(down.x, down.y + 0.3, down.z + 1.7, 180.0F, 45.0F));
		context.waitTicks(30);
		visit.photo("mend_floor");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(8);
		ValleyVisit.check(visit.server(p -> Species.all().stream().anyMatch(s -> s.move() == Species.Move.SUNK && p.getInventory().countItem(WoodlandItems.SPECIES.get(s.id())) > 0)),
			"somebody who dives can bring it up");
	}
}
