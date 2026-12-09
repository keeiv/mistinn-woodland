package life.shizune.woodland.test;

import life.shizune.woodland.client.FarBell;
import life.shizune.woodland.client.FarLight;
import life.shizune.woodland.client.Notices;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Talk;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Places;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.contents.TranslatableContents;

/** The lighthouse out at sea is dark until word comes from the inn; after that it is lit on most clear nights. */
public class WoodlandLighthouseTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.command("gamerule advance_time false");
			visit.command("weather clear");
			visit.stand(Places.STAGE.getX() + 0.5, Places.STAGE.getY() + 1.0, Places.STAGE.getZ() + 0.5, -12.0F, -2.0F);
			int night = -1;
			for (int day = 0; day < 6 && night < 0; day++) {
				if (FarLight.tonight(day)) {
					night = day;
				}
			}
			ValleyVisit.check(night >= 0, "some nights are lit");
			visit.command("time set " + (night * 24000L + 16000L));
			context.waitTicks(10);
			ValleyVisit.check(!context.computeOnClient(FarLight::lit), "before word comes from the inn, it stays dark");
			visit.photo("lighthouse_dark");
			visit.on(p -> Valley.change(p, l -> l.with(FarLight.WORD, 1)));
			context.waitTicks(10);
			ValleyVisit.check(context.computeOnClient(FarLight::lit), "after, it is lit at night");
			// that first lit night, early in the evening, the far bell answers, once
			visit.command("time set " + (night * 24000L + 14600L));
			context.waitTicks(10);
			context.waitFor(mc -> FarBell.ringing(), 100);
			context.waitTicks(20);
			visit.photo("lighthouse_answer");
			ValleyVisit.check(context.computeOnClient(mc -> Notices.today().stream().anyMatch(n -> n.getContents() instanceof TranslatableContents t
				&& t.getKey().equals("notice.woodland.farbell"))), "and a note says where to look");
			context.waitFor(mc -> !FarBell.ringing(), 400);
			ValleyVisit.check(visit.server(p -> Valley.of(p).has(FarBell.ANSWERED)), "the far bell answers the first night it is lit");
			visit.command("time set " + (night * 24000L + 16000L));
			context.waitTicks(10);
			int lit = 0;
			for (int i = 0; i < 200; i++) {
				lit += FarLight.bright(i) > 0.6F ? 1 : 0;
			}
			int flashes = lit;
			ValleyVisit.check(flashes > 10 && flashes < 60, "one slow flash to a long dark, " + flashes + " bright ticks in a turn");
			context.waitFor(mc -> FarLight.bright(mc.level.getGameTime()) > 0.9F, 400);
			visit.photo("lighthouse_lit");
			BlockPos[] spots = {Places.BELL, Places.ARRIVAL, Places.LANDING, Places.COTTAGE, Places.FIRE};
			for (int i = 0; i < spots.length; i++) {
				BlockPos spot = spots[i];
				visit.stand(spot.getX() + 0.5, spot.getY() + (i == 0 ? -2.0 : 0.0), spot.getZ() + 0.5, 20.0F, -3.0F);
				context.waitTicks(20);
				context.waitFor(mc -> FarLight.bright(mc.level.getGameTime()) > 0.9F, 400);
				visit.photo("lighthouse_from_" + i);
			}
			// a lit night stays lit past midnight: the forest's day turns at six in the morning, not at twelve
			int edge = -1;
			for (int day = 1; day < 40 && edge < 0; day++) {
				if (FarLight.tonight(day) && !FarLight.tonight(day - 1)) {
					edge = day;
				}
			}
			int both = edge;
			visit.command("time set " + (both * 24000L + 16000L));
			context.waitTicks(5);
			boolean evening = context.computeOnClient(FarLight::lit);
			visit.command("time set " + (both * 24000L + 20000L));
			context.waitTicks(5);
			boolean small = context.computeOnClient(FarLight::lit);
			ValleyVisit.check(evening && small, "a lit night stays lit after midnight (night " + both + ": 22:00 " + evening + ", 02:00 " + small + ")");
			int dark = 0;
			for (int day = 0; day < 300; day++) {
				dark += FarLight.tonight(day) ? 0 : 1;
			}
			int darkNights = dark;
			ValleyVisit.check(darkNights > 60 && darkNights < 140, "and on some nights it is dark as it used to be: " + darkNights + " in 300");
			String said = visit.server(p -> {
				for (int i = 0; i < 4; i++) {
					String key = Talk.pick(p, GuestKind.NIGHTPOST);
					if (key != null && key.endsWith(".lighthouse")) {
						return key;
					}
				}
				return "";
			});
			ValleyVisit.check(said.endsWith(".lighthouse"), "Nightpost mentions it: " + said);
		}
	}
}
