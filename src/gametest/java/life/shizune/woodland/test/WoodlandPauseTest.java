package life.shizune.woodland.test;

import java.util.List;
import life.shizune.woodland.client.title.Plaque;
import life.shizune.woodland.client.title.WoodlandPauseScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.PauseScreen;

/** The pause menu in the valley is the valley's own: plaques on cords, the day, what there is to do next; and it lets go again. */
public class WoodlandPauseTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, false)) {
			visit.stand(0.5, 75.0, 12.5, 200.0F, 5.0F);
			context.runOnClient(mc -> mc.gui.setScreen(new PauseScreen(true)));
			context.waitTicks(30);
			ValleyVisit.check(context.computeOnClient(mc -> mc.gui.screen() instanceof WoodlandPauseScreen), "the menu is the valley's own");
			List<String> keys = context.computeOnClient(mc -> ((WoodlandPauseScreen) mc.gui.screen()).plaques().stream().map(Plaque::key).toList());
			ValleyVisit.check(keys.containsAll(List.of("pause.woodland.back", "pause.woodland.notebook", "pause.woodland.world", "menu.woodland.options",
				"pause.woodland.home")), "with a plaque for everything the plain one does");
			visit.photo("pause_menu");
			// the plain one with no buttons (as F3 and Esc together open) stays as it is
			context.runOnClient(mc -> mc.gui.setScreen(new PauseScreen(false)));
			context.waitTicks(2);
			ValleyVisit.check(context.computeOnClient(mc -> mc.gui.screen() != null && mc.gui.screen().getClass() == PauseScreen.class), "the bare pause is left alone");
			context.runOnClient(mc -> mc.gui.setScreen(new PauseScreen(true)));
			context.waitTicks(2);
			context.runOnClient(mc -> ((WoodlandPauseScreen) mc.gui.screen()).plaques().getFirst().onPress(null));
			context.waitTicks(2);
			ValleyVisit.check(context.computeOnClient(mc -> mc.gui.screen() == null), "and the first plaque goes back to the valley");
		}
	}
}
