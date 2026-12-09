package life.shizune.woodland.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.Errands;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.guest.Talk;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.locale.Language;

/** Everybody has everyday things to say in their own voice, said once nothing more particular fits, in every language. */
public class WoodlandVoiceTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			List<String> said = visit.server(p -> {
				int today = Almanac.day(p.level()) + 1;
				List<String> lines = new ArrayList<>();
				for (GuestKind kind : GuestKind.values()) {
					// everything else heard today, so only the everyday chat is left
					for (Talk.Line line : Talk.lines(kind)) {
						if (!line.id().startsWith("chat_")) {
							Valley.change(p, l -> l.with("heard/" + kind.id() + "." + line.id(), today));
						}
					}
					lines.add(String.valueOf(Talk.pick(p, kind)));
				}
				return lines;
			});
			Woodland.LOGGER.info("[woodland test] said {}", said);
			ValleyVisit.check(said.stream().allMatch(s -> s.matches("talk\\.woodland\\.[a-z]+\\.chat_\\d+")), "everybody has everyday chat of their own");
			ValleyVisit.check(context.computeOnClient(mc -> said.stream().allMatch(Language.getInstance()::has)), "and it is written down");
			ValleyVisit.check(visit.server(p -> {
				for (GuestKind kind : GuestKind.values()) {
					if (Talk.lines(kind).stream().filter(l -> l.id().startsWith("chat_")).count() < 7) {
						return false;
					}
				}
				return true;
			}), "seven things each");
			visit.stand(GuestKind.BURR.place.getX() + 0.5, GuestKind.BURR.place.getY(), GuestKind.BURR.place.getZ() + 3.5, 180.0F, 10.0F);
			context.waitTicks(60);
			visit.on(p -> Errands.talk(p, Rounds.find(GuestKind.BURR)));
			context.waitTicks(80);
			visit.photo("voice_burr");
		}
	}
}
