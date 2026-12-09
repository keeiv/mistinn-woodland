package life.shizune.woodland.test;

import life.shizune.woodland.Woodland;
import life.shizune.woodland.world.ValleyShape;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;

/** The music follows the hour, the weather and the place, and the title has a piece of its own. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandTuneTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		hear(context, "music.title", "on the title screen");
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.stand(0.5, ValleyShape.GROUND + 1, 14.5, 180.0F, 0.0F);
			hour(context, visit, 0, "music.dawn");
			hour(context, visit, 5000, "music.day");
			hour(context, visit, 12000, "music.evening");
			hour(context, visit, 17000, "music.night");
			visit.command("weather rain");
			context.waitTicks(140);
			hear(context, "music.rain", "in the rain");
			visit.stand(17.5, 67.0, -10.8, 160.0F, 8.0F);
			hear(context, "music.home", "at home, rain or not");
		}
	}

	private static void hour(final ClientGameTestContext context, final ValleyVisit visit, final int time, final String piece) {
		visit.command("time set " + time);
		context.waitTicks(30);
		hear(context, piece, "at " + time);
	}

	private static void hear(final ClientGameTestContext context, final String piece, final String when) {
		Music music = context.computeOnClient(Minecraft::getSituationalMusic);
		boolean there = music != null && context.computeOnClient(mc -> mc.getSoundManager().getSoundEvent(Woodland.id(piece))) != null;
		String heard = music == null ? "nothing" : music.sound().value().location().getPath();
		ValleyVisit.check(there && heard.equals(piece), piece + " " + when + " (heard " + heard + ")");
	}
}
