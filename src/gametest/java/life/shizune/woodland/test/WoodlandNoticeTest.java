package life.shizune.woodland.test;

import life.shizune.woodland.client.Notices;
import life.shizune.woodland.client.title.WoodlandPauseScreen;
import life.shizune.woodland.net.Show;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;

/** The day's news comes on cards at the top right, no more than three at once, instead of in the chat. */
public class WoodlandNoticeTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			context.runOnClient(mc -> Notices.clear());
			visit.stand(4.5, 66.0, 14.5, 180.0F, 6.0F);
			visit.on(p -> {
				Show.notice(p, Component.translatable("message.woodland.season.summer"));
				Show.notice(p, Component.translatable("message.woodland.nameday", Component.translatable("guest.woodland.burr")));
				Show.notice(p, Component.translatable("message.woodland.journal.globe"));
				Show.notice(p, Component.translatable("message.woodland.season.autumn"));
			});
			context.waitFor(mc -> Notices.all().size() == 4, 100);
			ValleyVisit.check(true, "news comes to the corner of the screen");
			context.waitTicks(20);
			visit.photo("notice_cards");
			// three are shown, the fourth waits its turn and comes when one has gone
			context.waitFor(mc -> Notices.all().size() < 4, 600);
			ValleyVisit.check(context.computeOnClient(mc -> Notices.all().size() == 3), "a card goes once it has been read, and the one waiting comes up");
			context.waitFor(mc -> Notices.all().isEmpty(), 1200);
			ValleyVisit.check(true, "and in the end they have all gone");
			ValleyVisit.check(context.computeOnClient(mc -> Notices.today().size() == 4), "but today's news is still there to read again");
			context.setScreen(() -> new PauseScreen(true));
			context.waitTicks(10);
			ValleyVisit.check(context.computeOnClient(mc -> mc.gui.screen() instanceof WoodlandPauseScreen), "on the pause screen");
			visit.photo("notice_pause");
			context.setScreen(() -> null);
		}
	}
}
