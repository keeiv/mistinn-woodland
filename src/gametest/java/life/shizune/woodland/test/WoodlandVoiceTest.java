package life.shizune.woodland.test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.screen.TalkScreen;
import life.shizune.woodland.client.screen.Voices;
import life.shizune.woodland.guest.Errands;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Homestead;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.guest.Talk;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** Everybody has everyday things to say in their own voice, said once nothing more particular fits, in every language. */
public class WoodlandVoiceTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			// a few talks a day for five days, as somebody plays: the first of the day is about the day, later ones are chat
			int[] counts = new int[4];
			for (int day = 0; day < 5; day++) {
				visit.server(p -> {
					for (GuestKind kind : GuestKind.values()) {
						for (int time = 0; time < 4; time++) {
							String key = Talk.pick(p, kind);
							String id = key == null ? "" : key.substring(key.lastIndexOf('.') + 1);
							boolean chat = Talk.lines(kind).stream().anyMatch(l -> l.id().equals(id) && l.everyday());
							counts[(time == 0 ? 0 : 2) + (chat ? 1 : 0)]++;
						}
					}
					return true;
				});
				visit.command("time add 24000");
				context.waitTicks(5);
			}
			Woodland.LOGGER.info("[woodland test] first talks: {} particular, {} chat; later talks: {} particular, {} chat", counts[0], counts[1], counts[2], counts[3]);
			ValleyVisit.check(counts[3] >= counts[2] * 3, "after the first word of the day, guests mostly chat");
			ValleyVisit.check(counts[0] >= counts[1], "and the first word of the day is mostly about the day");
			// the same again, the way a player talks: through a guest, twice a day, for five days
			int[] played = new int[2];
			for (int day = 0; day < 5; day++) {
				visit.server(p -> {
					for (GuestKind kind : GuestKind.values()) {
						for (int time = 0; time < 2; time++) {
							Map<String, Integer> before = new HashMap<>(Valley.of(p).counts());
							Errands.talk(p, Rounds.find(kind));
							for (Map.Entry<String, Integer> heard : Valley.of(p).counts().entrySet()) {
								String id = heard.getKey().substring(heard.getKey().lastIndexOf('.') + 1);
								if (heard.getKey().startsWith("heard/" + kind.id() + ".") && !heard.getValue().equals(before.get(heard.getKey())) && time == 1) {
									played[Talk.lines(kind).stream().anyMatch(l -> l.id().equals(id) && l.aboutToday() && !l.when().contains("once")) ? 1 : 0]++;
								}
							}
						}
					}
					return true;
				});
				visit.command("time add 24000");
				context.waitTicks(5);
			}
			context.setScreen(() -> null);
			Woodland.LOGGER.info("[woodland test] second talks in play: {} about the day, {} not", played[1], played[0]);
			ValleyVisit.check(played[1] == 0 && played[0] > 20, "in play too, the second talk of a day is not about the day again");
			// a guest not spoken to for a week says so first, once
			String away = visit.server(p -> {
				int today = Almanac.day(p.level()) + 1;
				Valley.change(p, l -> l.with("spoke/frond", today - Talk.AWAY));
				String first = Talk.pick(p, GuestKind.FROND);
				String next = Talk.pick(p, GuestKind.FROND);
				return first + " then " + next;
			});
			ValleyVisit.check(away.startsWith("talk.woodland.frond.away then ") && !away.endsWith(".away"), "after a week away, Frond says it has been a while, once: " + away);
			ValleyVisit.check(context.computeOnClient(mc -> {
				for (GuestKind kind : GuestKind.values()) {
					if (!Language.getInstance().has("talk.woodland." + kind.id() + ".away")) {
						return false;
					}
				}
				return true;
			}), "and everybody has words for it");
			// what somebody has in hand is noticed
			String held = visit.server(p -> {
				// not heard lately (the part before marked everything heard)
				Valley.change(p, l -> l.with("friend/longreed", 3).with("heard/longreed.hold", 0));
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WoodlandItems.REED_ROD));
				String said = Talk.pick(p, GuestKind.LONGREED);
				p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				return String.valueOf(said);
			});
			ValleyVisit.check(held.equals("talk.woodland.longreed.hold"), "Longreed notices the rod in hand: " + held);
			// news of how things stand is not kept back for the morning: a debt on the house comes up on a later talk too
			String owed = visit.server(p -> {
				Valley.change(p.level().getServer(), l -> l.with(Homestead.OWED, 40));
				for (int time = 0; time < 3; time++) {
					String key = Talk.pick(p, GuestKind.BURR);
					if (key != null && key.endsWith(".owed")) {
						Valley.change(p.level().getServer(), l -> l.with(Homestead.OWED, 0));
						return key;
					}
				}
				Valley.change(p.level().getServer(), l -> l.with(Homestead.OWED, 0));
				return "";
			});
			ValleyVisit.check(owed.endsWith(".owed"), "news still comes up after the first word of the day: " + owed);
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
			ValleyVisit.check(java.util.Arrays.stream(GuestKind.values()).allMatch(k -> Voices.picture(k.id()) != null
				&& context.computeOnClient(mc -> mc.getResourceManager().getResource(Voices.picture(k.id())).isPresent())), "everybody has a picture to stand by their words");
			context.setScreen(() -> new TalkScreen("harmony", List.of(Component.translatable("talk.woodland.harmony.chat_2")), List.of()));
			context.waitTicks(30);
			visit.photo("voice_harmony_picture");
			context.setScreen(() -> null);
			ValleyVisit.check(java.util.Arrays.stream(GuestKind.values()).map(k -> Voices.of(k.id())).map(v -> v.sound().value().location() + "@" + v.pitch()).distinct().count()
				== GuestKind.values().length, "everybody sounds like themselves");
			int plain = ticksToWrite(context, "嗯嗯嗯嗯嗯嗯嗯嗯");
			int marked = ticksToWrite(context, "嗯。嗯。嗯。嗯。");
			Woodland.LOGGER.info("[woodland test] written in {} and {} ticks", plain, marked);
			ValleyVisit.check(marked >= plain + 6, "a full stop makes the words wait a beat");
			visit.stand(GuestKind.BURR.place.getX() + 0.5, GuestKind.BURR.place.getY(), GuestKind.BURR.place.getZ() + 3.5, 180.0F, 10.0F);
			context.waitTicks(60);
			visit.on(p -> Errands.talk(p, Rounds.find(GuestKind.BURR)));
			context.waitTicks(80);
			visit.photo("voice_burr");
			context.setScreen(() -> null);
			visit.stand(GuestKind.KETTLE.place.getX() + 0.5, GuestKind.KETTLE.place.getY(), GuestKind.KETTLE.place.getZ() + 3.5, 180.0F, 10.0F);
			visit.on(p -> Errands.talk(p, Rounds.find(GuestKind.KETTLE)));
			context.waitTicks(20);
			visit.photo("voice_kettle_speaking");
		}
	}

	/** How many ticks a talk screen takes to write out one line. */
	private static int ticksToWrite(final ClientGameTestContext context, final String line) {
		context.setScreen(() -> new TalkScreen("burr", List.of(Component.literal(line)), List.of()));
		int ticks = 0;
		while (!context.computeOnClient(mc -> mc.gui.screen() instanceof TalkScreen talk && talk.written()) && ticks < 200) {
			context.waitTick();
			ticks++;
		}
		context.setScreen(() -> null);
		return ticks;
	}
}
