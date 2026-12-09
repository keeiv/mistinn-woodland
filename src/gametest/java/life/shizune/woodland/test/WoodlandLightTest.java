package life.shizune.woodland.test;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.Mist;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.House;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import org.apache.commons.io.FileUtils;

/** A lamp lights the room it hangs in: at night every lantern in and about the cottage is bright beneath, and no fog hangs in the room. */
public class WoodlandLightTest implements FabricClientGameTest {
	/** Somewhere under a lantern, within a block of it, must be at least this bright. */
	private static final int LIT = 12;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		// a valley somebody has played, if WOODLAND_LIGHT says where a copy is kept; else a new one, built on
		String kept = System.getenv("WOODLAND_LIGHT");
		if (kept != null) {
			try {
				FileUtils.copyDirectory(new File(kept), new File("saves", "lit"));
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
		try (ValleyVisit visit = kept != null ? new ValleyVisit(context, "lit") : new ValleyVisit(context, false)) {
			BlockPos middle = House.SITE.middle();
			if (kept == null) {
				// built on as a player has it built: a room at a time, while they are away but the cottage is still in sight
				visit.stand(middle.getX() + 0.5, 90.0, middle.getZ() + 60.5, 180.0F, 20.0F);
				visit.on(p -> House.SITE.rebuild(p.level(), 0, 1));
				context.waitTicks(40);
				visit.on(p -> House.SITE.rebuild(p.level(), 1, 2));
				context.waitTicks(40);
			}
			visit.command("time set " + (Almanac.DAY / 24L * 23L));
			visit.stand(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 180.0F, 10.0F);
			context.waitTicks(40);
			List<BlockPos> lamps = visit.server(p -> {
				List<BlockPos> found = new ArrayList<>();
				for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-16, -8, -16), middle.offset(16, 10, 16))) {
					if (p.level().getBlockState(pos).is(Blocks.LANTERN)) {
						found.add(pos.immutable());
					}
				}
				return found;
			});
			int dark = 0;
			for (BlockPos lamp : lamps) {
				int server = visit.server(p -> p.level().getBrightness(LightLayer.BLOCK, lamp.below()));
				int client = context.computeOnClient(mc -> Minecraft.getInstance().level.getBrightness(LightLayer.BLOCK, lamp.below()));
				Woodland.LOGGER.info("[woodland test] lamp {}: server {}, client {}", lamp.toShortString(), server, client);
				if (Math.max(server, client) < LIT || client < LIT) {
					dark++;
				}
			}
			// where a player stands in the first room, looking at its lamps
			visit.stand(20.5, 67.0, -10.5, 120.0F, -5.0F);
			context.waitTicks(20);
			visit.photo("light_room");
			// and the valley's fog stays outside: under the cottage's ceiling there is none, out on the clearing there is
			ValleyVisit.check(context.computeOnClient(mc -> Mist.roofed(mc.level, mc.player.getEyePosition())), "the fog stays out of the room");
			visit.stand(0.5, 75.0, 12.5, 0.0F, 10.0F);
			ValleyVisit.check(!context.computeOnClient(mc -> Mist.roofed(mc.level, mc.player.getEyePosition())), "but not out of the clearing");
			ValleyVisit.check(!lamps.isEmpty(), "there are lamps in and about the cottage");
			ValleyVisit.check(dark == 0, "and every one of them lights what is under it");
		}
	}
}
