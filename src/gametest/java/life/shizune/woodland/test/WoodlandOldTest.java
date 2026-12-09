package life.shizune.woodland.test;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import life.shizune.woodland.client.notebook.Goals;
import life.shizune.woodland.guest.Errands;
import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.registry.WoodlandBlocks;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Hall;
import life.shizune.woodland.world.House;
import life.shizune.woodland.world.Isles;
import life.shizune.woodland.world.Rim;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.commons.io.FileUtils;

/** Opens a valley an earlier version made, if {@code WOODLAND_OLD} says where one is kept: what was there stays, what is new has come. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandOldTest implements FabricClientGameTest {
	private static final String WORLD = "Old";

	@Override
	public void runTest(final ClientGameTestContext context) {
		String kept = System.getenv("WOODLAND_OLD");
		if (TestFilter.skip(getClass()) || kept == null) {
			return;
		}
		try {
			FileUtils.copyDirectory(new File(kept), new File("saves", WORLD));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		try (ValleyVisit visit = new ValleyVisit(context, WORLD)) {
			ValleyVisit.check(visit.server(p -> Valley.of(p.level()).has(Valley.HOME) && Valley.of(p.level()).many("name/") >= 30), "the words and the story are still there");
			ValleyVisit.check(visit.server(p -> Valley.of(p.level()).has("renewed/4")), "the land has been caught up with");
			ValleyVisit.check(visit.server(p -> {
				BlockState pane = p.level().getBlockState(new BlockPos(15, 68, -10));
				return pane.is(Blocks.GLASS_PANE) && pane.getValue(CrossCollisionBlock.EAST) && pane.getValue(CrossCollisionBlock.WEST);
			}), "the window by the door is whole");
			visit.on(p -> p.sendSystemMessage(Component.literal("影繪館的牆上，牠們一個接一個走過去，".repeat(4)), true));
			visit.command("gamerule send_command_feedback false");
			visit.command("time set 6000");
			visit.stand(17.5, 66.0, -2.5, 180.0F, 4.0F);
			ValleyVisit.check(visit.server(p -> p.level().getBlockState(Rim.MAILBOX).is(WoodlandBlocks.MAILBOX)), "there is a letter box before the cottage");
			visit.photo("old_cottage");
			visit.stand(3.5, 66.0, 10.0, 180.0F, 0.0F);
			context.waitFor(mc -> Hall.stage(Valley.of(mc.level)) >= 1, 1600);
			ValleyVisit.check(true, "the House of Shadows goes up there too");
			visit.photo("old_clearing");
			visit.stand(-13.5, 66.0, 8.5, 0.0F, 4.0F);
			visit.photo("old_shop");
			// talking still works on an old save, whose marks were kept the old way
			String talked = visit.server(p -> {
				int spoke = 0;
				int here = 0;
				for (GuestKind kind : GuestKind.values()) {
					GuestEntity guest = Rounds.find(kind);
					if (guest != null) {
						here++;
						Errands.talk(p, guest);
						spoke += Valley.of(p).count("spoke/" + kind.id()) > 0 || Valley.of(p).count("talked/" + kind.id()) > 0 ? 1 : 0;
					}
				}
				return spoke + " of " + here;
			});
			context.setScreen(() -> null);
			ValleyVisit.check(!talked.startsWith("0 ") && talked.substring(0, talked.indexOf(' ')).equals(talked.substring(talked.lastIndexOf(' ') + 1)),
				"and everybody there can be talked to: " + talked);
			visit.on(p -> House.SITE.rebuild(p.level(), 0, 6));
			visit.stand(32.0, 74.0, 0.5, 130.0F, 20.0F);
			visit.photo("old_house");
			visit.stand(0.5, 110.0, 20.0, 180.0F, 70.0F);
			visit.photo("old_above");
			visit.on(p -> Isles.SITE.rebuild(p.level(), 0, 1));
			context.waitTicks(25);
			ValleyVisit.check(context.computeOnClient(mc -> raftHint()), "the notebook says how to take the raft out");
			visit.stand(17.5, 64.0, 11.5, 180.0F, 0.0F);
			context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("sail", "new", 1)));
			context.waitTicks(120);
			ValleyVisit.check(visit.server(p -> Isles.here(p.level()) && Valley.of(p.level()).has(Valley.HOME)), "the raft goes out from there as well");
			visit.photo("old_isle");
			ValleyVisit.check(!context.computeOnClient(mc -> raftHint()), "and stops saying so once an isle has been found");
		}
	}

	private static boolean raftHint() {
		return Goals.now().stream().anyMatch(goal -> goal.getContents() instanceof TranslatableContents words && words.getKey().equals("goal.woodland.raft"));
	}
}
