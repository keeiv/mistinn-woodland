package life.shizune.woodland.test;

import life.shizune.woodland.client.screen.TalkScreen;
import life.shizune.woodland.guest.Errands;
import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Questions;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.locale.Language;

/** A neighbour asks something small, keeps the answer, and a few days later says what came of it. */
public class WoodlandQuestionTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			ValleyVisit.check(context.computeOnClient(mc -> {
				Language language = Language.getInstance();
				for (GuestKind kind : GuestKind.values()) {
					for (int which = 1; which <= Questions.EACH; which++) {
						String id = kind.id() + "." + which;
						for (String key : new String[] {"ask." + id, "option.q." + id + ".a", "option.q." + id + ".b", "answered." + id + ".a", "answered." + id + ".b",
							"recall." + id + ".a", "recall." + id + ".b"}) {
							String full = key.substring(0, key.indexOf('.')) + ".woodland" + key.substring(key.indexOf('.'));
							if (!language.has(full)) {
								return false;
							}
						}
					}
				}
				return true;
			}), "everybody has two questions, each with two answers, a thank-you for each, and what came of it");
			visit.on(p -> {
				GuestEntity kettle = Rounds.find(GuestKind.KETTLE);
				p.connection.teleport(kettle.getX() + 2.0, kettle.getY(), kettle.getZ(), 90.0F, 5.0F);
			});
			context.waitTicks(10);
			ValleyVisit.check(!visit.server(p -> Questions.askNow(p, Rounds.find(GuestKind.KETTLE))), "a stranger is not asked anything");
			visit.on(p -> Valley.change(p, l -> l.with("friend/kettle", 5)));
			ValleyVisit.check(visit.server(p -> Questions.askNow(p, Rounds.find(GuestKind.KETTLE))), "a friend is");
			context.waitFor(mc -> mc.gui.screen() instanceof TalkScreen, 100);
			context.waitTicks(140);
			visit.photo("question_asked");
			context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("q.kettle.1.a", "kettle", 1)));
			context.waitTicks(30);
			visit.photo("question_answered");
			ValleyVisit.check(visit.server(p -> Valley.of(p).count("q/kettle.1") == 1), "the answer is kept: sweet");
			ValleyVisit.check(visit.server(p -> Valley.of(p).count("friend/kettle") == 6), "and being asked and answering brings them a little closer");
			context.runOnClient(mc -> ClientPlayNetworking.send(new Ask("q.kettle.1.b", "kettle", 1)));
			context.waitTicks(10);
			ValleyVisit.check(visit.server(p -> Valley.of(p).count("q/kettle.1") == 1), "an answer is not taken back");
			visit.on(p -> Valley.change(p, l -> l.with("friend/burr", 5)));
			ValleyVisit.check(!visit.server(p -> Questions.askNow(p, Rounds.find(GuestKind.BURR))), "and nobody else asks for a day or two");
			context.setScreen(() -> null);
			visit.command("time add 48000");
			context.waitTicks(10);
			// its old memories already heard, so that one does not come first
			visit.on(p -> Valley.change(p, l -> l.with("memory/kettle", 9)));
			visit.on(p -> Errands.talk(p, Rounds.find(GuestKind.KETTLE)));
			context.waitTicks(30);
			visit.photo("question_recalled");
			ValleyVisit.check(visit.server(p -> Valley.of(p).has("qsaid/kettle.1")), "two days on, Kettle tells what it did about it");
			context.setScreen(() -> null);
		}
	}
}
