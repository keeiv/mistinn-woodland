package life.shizune.woodland.test;

import java.util.List;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.WoodlandClient;
import life.shizune.woodland.client.film.OpeningFilm;
import life.shizune.woodland.client.film.OpeningFilmScreen;
import life.shizune.woodland.net.Show;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Somebody new to the valley sees the opening: the view goes through the valley and comes back to them; Esc cuts it short. */
public class WoodlandFilmTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		ValleyVisit.check(System.getProperty("fabric.client.gametest") != null, "the other tests are spared the opening");
		OpeningFilm.want(true);
		try (ValleyVisit visit = new ValleyVisit(context, false)) {
			context.waitFor(mc -> OpeningFilm.current() != null, 2400);
			ValleyVisit.check(context.computeOnClient(mc -> mc.gui.screen() instanceof OpeningFilmScreen && mc.gui.hud.isHidden()),
				"the opening plays over the world, the hud put away");
			Vec3 start = context.computeOnClient(mc -> mc.player.position());
			int[] at = {110, 175, 205, 235, 340, 470, 535, 560};
			String[] names = {"film_fog", "film_walk", "film_path", "film_walk_end", "film_hand", "film_bell", "film_back_early", "film_back"};
			Vec3 stopped = start;
			for (int i = 0; i < at.length; i++) {
				int tick = at[i];
				context.waitFor(mc -> OpeningFilm.current() == null || OpeningFilm.current().ticks() >= tick, 900);
				visit.photo(names[i]);
				if (tick == 340) {
					stopped = context.computeOnClient(mc -> mc.player.position());
				}
			}
			Vec3 walked = stopped;
			Woodland.LOGGER.info("[woodland test] walked {} blocks up the path", String.format("%.1f", start.distanceTo(walked)));
			ValleyVisit.check(start.distanceTo(walked) > 3.0, "they walk up the path in the opening, not stand at its foot");
			ValleyVisit.check(context.computeOnClient(mc -> mc.player.position().distanceTo(walked) < 0.2 && mc.player.onGround()),
				"and have stopped, on their feet, where the rest of it was laid");
			context.waitFor(mc -> OpeningFilm.current() == null, 400);
			context.waitTicks(5);
			ValleyVisit.check(context.computeOnClient(mc -> mc.gui.screen() == null && !mc.gui.hud.isHidden()
				&& mc.options.getCameraType() == CameraType.FIRST_PERSON), "and the view and the hud are theirs again after");
			ValleyVisit.check(!context.computeOnClient(mc -> WoodlandClient.telling()), "its lines were shown in the film, not told again");
			// a second opening, cut short: what it had not yet shown is told as usual
			context.runOnClient(mc -> OpeningFilm.takes(new Show(Show.TALE, "arrive",
				List.of(Component.literal("one"), Component.literal("two"), Component.literal("three"), Component.literal("four")), List.of())));
			context.waitFor(mc -> OpeningFilm.current() != null && OpeningFilm.current().ticks() > 30, 400);
			context.setScreen(() -> null);
			context.waitTicks(2);
			ValleyVisit.check(context.computeOnClient(mc -> OpeningFilm.current() == null && WoodlandClient.telling()
				&& mc.options.getCameraType() == CameraType.FIRST_PERSON), "Esc ends it, and the lines it had not shown are told over the world");
		}
		// a valley that already rings (the free way of playing) has a shorter opening of its own
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			context.waitFor(mc -> OpeningFilm.current() != null, 2400);
			ValleyVisit.check(context.computeOnClient(mc -> OpeningFilm.current().length < 400), "somebody coming to a valley that rings sees a shorter opening");
			context.waitFor(mc -> OpeningFilm.current() == null || OpeningFilm.current().ticks() >= 200, 600);
			visit.photo("film_late_path");
			context.waitFor(mc -> OpeningFilm.current() == null, 400);
			context.waitTicks(5);
			ValleyVisit.check(context.computeOnClient(mc -> mc.gui.screen() == null && !mc.gui.hud.isHidden()
				&& mc.options.getCameraType() == CameraType.FIRST_PERSON), "and is handed the view after it too");
		} finally {
			OpeningFilm.want(false);
		}
	}
}
