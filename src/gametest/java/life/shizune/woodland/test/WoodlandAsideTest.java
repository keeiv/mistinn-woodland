package life.shizune.woodland.test;

import life.shizune.woodland.client.Asides;
import life.shizune.woodland.client.Greetings;
import life.shizune.woodland.guest.Caller;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.ValleyFolk;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Two guests standing together talk to each other now and then, when somebody is near enough to overhear. */
public class WoodlandAsideTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			ValleyVisit.check(context.computeOnClient(mc -> {
				Language language = Language.getInstance();
				for (GuestKind kind : GuestKind.values()) {
					for (int i = 1; i <= 4; i++) {
						String line = language.getOrDefault("aside.woodland." + kind.id() + "." + i);
						if (!language.has("aside.woodland." + kind.id() + "." + i) || line.indexOf("%s") != line.lastIndexOf("%s") || !line.contains("%s")) {
							return false;
						}
					}
					for (int i = 1; i <= 3; i++) {
						if (!language.has("reply.woodland." + kind.id() + "." + i)) {
							return false;
						}
					}
				}
				return true;
			}), "everybody has four things to say to a neighbour, each naming them once, and three ways to answer");
			ValleyVisit.check(context.computeOnClient(mc -> {
				for (Caller caller : Caller.values()) {
					if (Asides.many("aside.woodland." + caller.id()) < 3 || Asides.many("reply.woodland." + caller.id()) < 3) {
						return false;
					}
				}
				return Asides.many("aside.woodland.whorl") == 4;
			}), "and those passing through join in, with three or four things of their own");
			visit.command("time set 6000");
			BlockPos burr = GuestKind.BURR.place;
			// Kettle comes over to Burr's stall
			visit.server(p -> {
				AABB all = new AABB(burr).inflate(80.0);
				for (ValleyFolk folk : p.level().getEntitiesOfClass(ValleyFolk.class, all)) {
					if (folk.id().equals("kettle")) {
						// in front of the counter, and kept there for the picture
						folk.teleportTo(burr.getX() + 1.5, burr.getY(), burr.getZ() + 2.0);
						folk.setNoAi(true);
					}
				}
				return true;
			});
			context.runOnClient(mc -> Greetings.clear());
			// near enough to overhear, not so near that they greet
			visit.stand(burr.getX() + 0.5, burr.getY(), burr.getZ() + 7.5, 180.0F, 15.0F);
			context.waitFor(mc -> key(mc, "aside.woodland.") != null, 400);
			String said = context.computeOnClient(mc -> key(mc, "aside.woodland."));
			ValleyVisit.check(said.startsWith("aside.woodland.burr.") || said.startsWith("aside.woodland.kettle."), "one of them says something to the other: " + said);
			context.waitTicks(30);
			visit.photo("aside_said");
			context.waitFor(mc -> key(mc, "reply.woodland.") != null, 200);
			String answer = context.computeOnClient(mc -> key(mc, "reply.woodland."));
			ValleyVisit.check(!answer.substring(15).startsWith(said.substring(15, said.lastIndexOf('.'))), "and the other answers in its own way: " + answer);
			context.waitTicks(20);
			visit.photo("aside_answer");
			context.waitFor(mc -> key(mc, "reply.woodland.") == null, 200);
			context.waitTicks(200);
			ValleyVisit.check(context.computeOnClient(mc -> key(mc, "aside.woodland.") == null), "and they do not start again straight away");
			visit.server(p -> {
				p.level().getEntitiesOfClass(ValleyFolk.class, new AABB(burr).inflate(20.0)).forEach(f -> f.setNoAi(false));
				return true;
			});
		}
	}

	/** The key of what some guest near has over its head now, if it starts so. */
	private static @Nullable String key(final Minecraft mc, final String start) {
		for (ValleyFolk folk : mc.level.getEntitiesOfClass(ValleyFolk.class, mc.player.getBoundingBox().inflate(20.0))) {
			Component over = Greetings.over(folk.getId());
			if (over != null && over.getContents() instanceof TranslatableContents t && t.getKey().startsWith(start)) {
				return t.getKey();
			}
		}
		return null;
	}
}
