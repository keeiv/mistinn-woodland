package life.shizune.woodland.test;

import life.shizune.woodland.client.FarBell;
import life.shizune.woodland.client.Greetings;
import life.shizune.woodland.client.screen.Voices;
import life.shizune.woodland.guest.Caller;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.ValleyFolk;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Coming near a guest, it says something small over its head, in words of its own, and not again straight away. */
public class WoodlandGreetTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			ValleyVisit.check(context.computeOnClient(mc -> {
				for (GuestKind kind : GuestKind.values()) {
					for (String which : new String[] {"morning", "day", "night", "any_1", "any_2", "rain"}) {
						if (!Language.getInstance().has("greet.woodland." + kind.id() + "." + which)) {
							return false;
						}
					}
				}
				return true;
			}), "everybody has six greetings written down");
			ValleyVisit.check(context.computeOnClient(mc -> {
				for (Caller caller : Caller.values()) {
					for (String which : new String[] {"morning", "day", "night", "any_1", "any_2", "rain"}) {
						if (!Language.getInstance().has("greet.woodland." + caller.id() + "." + which)) {
							return false;
						}
					}
					if (Voices.of(caller.id()) == Voices.of("nobody")) {
						return false;
					}
				}
				return true;
			}), "and so has everybody passing through, each in a voice of its own");
			ValleyVisit.check(Greetings.which(7.0, 0).equals("morning") && Greetings.which(13.0, 1).equals("day") && Greetings.which(22.0, 0).equals("night")
				&& Greetings.which(2.0, 1).equals("night") && Greetings.which(13.0, 2).equals("any_1") && Greetings.which(7.0, 3).equals("any_2"),
				"the hour chooses good morning or good night, and now and then something else");
			ValleyVisit.check(Greetings.which(7.0, 0, true).equals("rain") && Greetings.which(7.0, 3, true).equals("any_2") && Greetings.which(7.0, 0, false).equals("morning"),
				"in the rain they mostly talk about the rain");
			context.runOnClient(mc -> Greetings.clear());
			visit.stand(GuestKind.BURR.place.getX() + 0.5, GuestKind.BURR.place.getY(), GuestKind.BURR.place.getZ() + 3.5, 180.0F, 10.0F);
			context.waitFor(mc -> burr(mc) != null && Greetings.over(burr(mc).getId()) != null, 200);
			String said = context.computeOnClient(mc -> Greetings.over(burr(mc).getId()).getContents() instanceof TranslatableContents t ? t.getKey() : "");
			ValleyVisit.check(said.startsWith("greet.woodland.burr."), "Burr greets in its own words: " + said);
			context.waitTicks(20);
			visit.photo("greet_burr");
			context.waitFor(mc -> Greetings.over(burr(mc).getId()) == null, 200);
			context.waitTicks(200);
			ValleyVisit.check(context.computeOnClient(mc -> Greetings.over(burr(mc).getId()) == null), "and not again straight away");
			// the far bell: some nights, not most; and Patter does not keep time with it
			int nights = 0;
			for (int day = 0; day < 700; day++) {
				nights += FarBell.tonight(day) ? 1 : 0;
			}
			int rings = nights;
			ValleyVisit.check(rings > 60 && rings < 140, "the far bell rings on about one night in seven: " + rings + " in 700");
			visit.stand(GuestKind.PATTER.place.getX() + 0.5, GuestKind.PATTER.place.getY(), GuestKind.PATTER.place.getZ() + 4.5, 180.0F, 10.0F);
			context.waitTicks(10);
			context.runOnClient(mc -> FarBell.start(mc, 99));
			context.waitTicks(5);
			ValleyVisit.check(context.computeOnClient(mc -> FarBell.ringing() && patter(mc) != null && Greetings.over(patter(mc).getId()) != null
				&& Greetings.over(patter(mc).getId()).getContents() instanceof TranslatableContents t && t.getKey().equals("greet.woodland.patter.three")),
				"it rings, and Patter stops and lets it go by");
			context.waitTicks(20);
			visit.photo("far_bell_patter");
			context.waitFor(mc -> !FarBell.ringing(), 400);
		}
	}

	private static ValleyFolk patter(final Minecraft mc) {
		return mc.level.getEntitiesOfClass(ValleyFolk.class, mc.player.getBoundingBox().inflate(16.0)).stream().filter(f -> f.id().equals("patter")).findFirst().orElse(null);
	}

	private static ValleyFolk burr(final Minecraft mc) {
		return mc.level.getEntitiesOfClass(ValleyFolk.class, mc.player.getBoundingBox().inflate(12.0)).stream().filter(f -> f.id().equals("burr")).findFirst().orElse(null);
	}
}
