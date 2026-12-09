package life.shizune.woodland.test;

import java.util.List;
import life.shizune.woodland.client.notebook.NotebookScreen;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.network.chat.Component;

/** Pointing at a neighbour's name in the notebook shows who it is: trade, a few words, its saying, and what it loves. */
public class WoodlandPeopleTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			String first = context.computeOnClient(mc -> String.join("\n", NotebookScreen.card(GuestKind.KETTLE).stream().map(Component::getString).toList()));
			ValleyVisit.check(first.contains("Bubble!") && first.contains("not yet known"), "a card names Kettle's saying, and keeps what it loves for later:\n" + first);
			visit.on(p -> Valley.change(p, l -> l.with("friend/kettle", 12)));
			context.waitTicks(10);
			String later = context.computeOnClient(mc -> String.join("\n", NotebookScreen.card(GuestKind.KETTLE).stream().map(Component::getString).toList()));
			ValleyVisit.check(!later.contains("not yet known") && later.contains("Loves:"), "and a good friend knows what it loves:\n" + later);
			visit.on(p -> Valley.change(p, l -> l.with("q/kettle.1", 2)));
			context.waitTicks(10);
			String told = context.computeOnClient(mc -> String.join("\n", NotebookScreen.card(GuestKind.KETTLE).stream().map(Component::getString).toList()));
			ValleyVisit.check(told.contains("You've told them:") && told.contains("Tea: Bitter"), "and what one told it, when it asked:\n" + told);
			context.setScreen(() -> new NotebookScreen(NotebookScreen.Tab.PEOPLE));
			context.waitTicks(5);
			// the cursor on Kettle's name: the page's first name is a row under its heading, fifteen apart
			int row = List.of(GuestKind.values()).indexOf(GuestKind.KETTLE);
			double[] at = context.computeOnClient(mc -> {
				double scale = mc.getWindow().getGuiScale();
				int left = (mc.getWindow().getGuiScaledWidth() - 320) / 2;
				int top = Math.max(22, (mc.getWindow().getGuiScaledHeight() - 200) / 2 + 8);
				return new double[] {(left + 17 + 12) * scale, (top + 13 + 16 + row * 15 + 4) * scale};
			});
			context.getInput().setCursorPos(at[0], at[1]);
			context.waitTicks(5);
			visit.photo("people_card");
			context.setScreen(() -> null);
		}
	}
}
