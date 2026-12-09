package life.shizune.woodland.test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import life.shizune.woodland.client.screen.IsleScreen;
import life.shizune.woodland.guest.Song;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Isle;
import life.shizune.woodland.world.IsleKind;
import life.shizune.woodland.world.Isles;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The raft on the pond, all twelve kinds of isle, a name for one, the fog round them, and the way home. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandIsleTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		ValleyVisit.check(IntStream.range(0, 12).mapToObj(n -> new Isle(n).kind()).distinct().count() == 12, "the first twelve isles are all different");
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.command("gamerule advance_time false");
			visit.command("time set 6000");
			visit.command("clear @a");
			visit.on(p -> Isles.SITE.rebuild(p.level(), 0, 1));
			visit.stand(13.5, 66.0, 6.5, -45.0F, 18.0F);
			visit.photo("isle_raft");
			visit.stand(17.5, 64.0, 11.5, 180.0F, 0.0F);
			visit.on(p -> Show.to(p, Show.ISLES, "", List.of()));
			context.waitForScreen(IsleScreen.class);
			visit.photo("isle_bell");
			context.setScreen(() -> null);
			sail(context, "new");
			ValleyVisit.check(visit.server(p -> Isles.here(p.level()) && Valley.of(p.level()).count(Isles.FOUND) == 1), "the raft goes out, and the valley's book comes along");
			ValleyVisit.check(visit.server(p -> p.position().distanceTo(new Isle(0).landing()) < 1.5), "and lands at the isle");
			context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("islename", "第一座島", 1)));
			context.waitTicks(10);
			ValleyVisit.check(context.computeOnClient(mc -> Isles.name(Valley.of(mc.level), 0).equals("第一座島")), "it takes a name");
			visit.on(p -> Show.to(p, Show.ISLES, "", List.of()));
			context.waitForScreen(IsleScreen.class);
			visit.photo("isle_name");
			context.setScreen(() -> null);
			ValleyVisit.check(visit.server(p -> {
				p.connection.teleport(70.0, 64.0, 0.0, 90.0F, 0.0F);
				return p.getX() > 60.0;
			}), "somebody swims a long way out");
			context.waitTicks(40);
			ValleyVisit.check(visit.server(p -> p.position().distanceTo(new Isle(0).landing()) < 2.0), "the fog turns people round out here too");
			sail(context, "home");
			ValleyVisit.check(visit.server(p -> p.level().dimension() == Level.OVERWORLD), "the way home is always open");
			sail(context, "new");
			ValleyVisit.check(visit.server(p -> !Isles.here(p.level())), "a second new isle wants reeds");
			visit.on(p -> Valley.change(p.level().getServer(), l -> l.with(Isles.FOUND, 12)));
			for (int n = 0; n < 12; n++) {
				this.look(context, visit, new Isle(n));
			}
			ValleyVisit.check(visit.server(p -> p.getInventory().countItem(WoodlandItems.RAFT_TOKEN) == 1), "the fifth kind of isle brings the raft's tally, once");
			visit.stand(0.5, 67.0, 20.5, 180.0F, 0.0F);
			visit.on(Isles::aboard);
			context.waitTicks(60);
			ValleyVisit.check(visit.server(p -> p.position().distanceTo(new Vec3(17.5, 64.0, 11.5)) < 2.0), "held up, it brings somebody to the pond's raft");
			sail(context, "3");
			visit.on(p -> {
				Valley.change(p, l -> l.with("song/home"));
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WoodlandItems.FLUTE));
			});
			context.runOnClient(mc -> Song.HOME.notes.chars().forEach(note -> ClientPlayNetworking.send(new Ask("note", "", note - '0' + 1))));
			context.waitTicks(60);
			ValleyVisit.check(visit.server(p -> !Isles.here(p.level()) && p.position().distanceTo(new Vec3(17.5, 66.0, -2.5)) < 2.0), "the song home reaches across the sea");
			visit.stand(17.5, 64.0, 11.5, 180.0F, 0.0F);
			visit.on(p -> Show.to(p, Show.ISLES, "", List.of()));
			context.waitForScreen(IsleScreen.class);
			visit.photo("isle_list");
			context.setScreen(() -> null);
		}
	}

	/** Whether somebody in the very middle can get back to the raft on foot, or swimming, with no jump higher than a block. */
	private static boolean walk(final ServerLevel level, final Isle isle) {
		BlockPos from = new BlockPos(isle.x() + 3, isle.surface(isle.x() + 3, 3) + 1, 3);
		Deque<BlockPos> next = new ArrayDeque<>(List.of(from));
		Set<BlockPos> seen = new HashSet<>(next);
		while (!next.isEmpty()) {
			BlockPos at = next.poll();
			if (at.closerToCenterThan(isle.landing(), 2.0)) {
				return true;
			}
			for (Direction side : Direction.Plane.HORIZONTAL) {
				for (int up = 1; up >= -3; up--) {
					BlockPos to = at.relative(side).above(up);
					if (open(level, to) && open(level, to.above()) && (up < 1 || open(level, at.above(2))) && !open(level, to.below()) && Math.abs(to.getX() - isle.x()) < 40
						&& Math.abs(to.getZ()) < 50 && seen.add(to)) {
						next.add(to);
					}
				}
			}
		}
		return false;
	}

	private static boolean open(final ServerLevel level, final BlockPos pos) {
		BlockState there = level.getBlockState(pos);
		return there.getCollisionShape(level, pos).isEmpty() && there.getFluidState().isEmpty();
	}

	private static void sail(final ClientGameTestContext context, final String where) {
		context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("sail", where, 1)));
		context.waitTicks(50);
		context.waitFor(mc -> mc.gui.screen() == null && mc.level != null, 400);
		context.waitTicks(30);
	}

	private void look(final ClientGameTestContext context, final ValleyVisit visit, final Isle isle) {
		visit.command("time set " + (isle.number() == 7 || isle.kind().id().equals("lanterns") ? 14500 : 6000));
		visit.stand(17.5, 64.0, 11.5, 180.0F, 0.0F);
		sail(context, String.valueOf(isle.number()));
		context.waitTicks(60);
		visit.photo("isle_" + isle.kind().id());
		visit.command("gamemode spectator @a");
		visit.on(p -> p.connection.teleport(isle.x() + 0.5, 90.0, 34.5, 180.0F, 40.0F));
		context.runOnClient(mc -> mc.gui.hud.toggle());
		context.waitTicks(40);
		visit.photo("over_" + isle.kind().id());
		ValleyVisit.check(visit.server(p -> walk(p.level(), isle)), "the raft can be reached from the middle of " + isle.kind().id());
		double near = isle.kind().pool() + 9.0;
		double eye = isle.surface(isle.x(), (int) near) + (isle.kind() == IsleKind.STAR ? 9.0 : 5.0);
		visit.on(p -> p.connection.teleport(isle.x() + 4.5, eye, near, 160.0F, 24.0F));
		context.waitTicks(30);
		visit.photo("near_" + isle.kind().id());
		visit.on(p -> p.connection.teleport(isle.x() - 8.5, eye, -near, -35.0F, 24.0F));
		context.waitTicks(30);
		visit.photo("back_" + isle.kind().id());
		context.runOnClient(mc -> mc.gui.hud.toggle());
		visit.command("gamemode survival @a");
		visit.on(p -> p.connection.teleport(isle.landing().x, isle.landing().y, isle.landing().z, 180.0F, 0.0F));
		context.waitTicks(5);
		sail(context, "home");
	}
}
