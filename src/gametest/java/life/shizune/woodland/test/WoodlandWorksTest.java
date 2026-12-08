package life.shizune.woodland.test;

import life.shizune.woodland.client.notebook.NotebookScreen;
import life.shizune.woodland.guest.Work;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Keepsafe;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;

/** Everything the valley can build together: each in turn, looked at once it stands. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandWorksTest implements FabricClientGameTest {
	/** Where to stand and look from, for each. */
	private static final double[][] VIEWS = {{44.5, 67, 4.5, -160, 8}, {2.5, 67, 24.5, 160, 5}, {0.5, 67, 18.5, 180, -2}, {2.5, 66, 13.5, -50, 5}, {-43.5, 67, 6.5, 180, 0}, {-46.5, 67, 8.5, 130, -12},
		{-24.5, 67, -33.5, 180, 12}, {8.5, 68, 49.5, -25, -14}, {2.8, 66, 19.5, 0, -8}, {60.5, 66, 56.5, -65, 4}};

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.command("time set 4000");
			visit.command("gamemode creative");
			BlockPos own = new BlockPos(7, 66, 17);
			visit.on(p -> {
				p.level().setBlockAndUpdate(own, Blocks.CAKE.defaultBlockState());
				Keepsafe.mark(p.level(), own, true);
			});
			for (Work work : Work.values()) {
				ValleyVisit.check(visit.server(p -> Work.next(Valley.of(p.level()))) == work, work + " is next");
				double[] view = VIEWS[work.ordinal()];
				visit.stand(view[0], view[1], view[2], (float) view[3], (float) view[4]);
				visit.on(p -> {
					work.plan().build(p.level());
					Valley.change(p.level().getServer(), l -> l.with("work/" + work.id()));
				});
				context.waitTicks(30);
				visit.photo("work_" + work.id());
			}
			ValleyVisit.check(visit.server(p -> p.level().getBlockState(own).is(Blocks.CAKE)), "what somebody set down is built round");
			ValleyVisit.check(visit.server(p -> Work.next(Valley.of(p.level()))) == null, "everything stands");
			visit.command("gamemode survival");
			visit.stand(-24.5, 65.2, -42.5, 0.0F, 20.0F);
			context.waitTicks(40);
			ValleyVisit.check(visit.server(p -> p.hasEffect(MobEffects.SPEED)), "warm feet");
			visit.stand(-55.5, 74, 1.5, 120.0F, 5.0F);
			context.waitTicks(30);
			visit.photo("work_lookout_top");
			visit.stand(-42.5, 66, -3.0, 180.0F, 5.0F);
			context.waitTicks(20);
			visit.photo("work_greenhouse_inside");
			visit.on(p -> Valley.change(p.level().getServer(), l -> {
				Ledger all = l;
				for (Species species : Species.all()) {
					all = all.with("name/" + species.id());
				}
				return all;
			}));
			context.waitTicks(5);
			context.setScreen(NotebookScreen::new);
			context.waitTicks(5);
			visit.photo("work_notebook");
		}
	}
}
