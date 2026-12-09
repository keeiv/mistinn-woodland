package life.shizune.woodland.test;

import java.util.List;
import life.shizune.woodland.client.Greetings;
import life.shizune.woodland.client.film.OpeningFilm;
import life.shizune.woodland.client.notebook.NotebookScreen;
import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Questions;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.guest.ValleyFolk;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.phys.AABB;

/** The first hour as a player in Chinese sees it: the opening's subtitles, the first goals, words over heads, a neighbour's card. */
public class WoodlandChineseTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		speak(context, "zh_tw");
		try {
			OpeningFilm.want(true);
			try (ValleyVisit visit = new ValleyVisit(context, false)) {
				context.waitFor(mc -> OpeningFilm.current() != null, 2400);
				int[] at = {175, 340, 470, 535};
				for (int tick : at) {
					context.waitFor(mc -> OpeningFilm.current() == null || OpeningFilm.current().ticks() >= tick, 900);
					visit.photo("zh_film_" + tick);
				}
				context.waitFor(mc -> OpeningFilm.current() == null, 600);
				context.waitTicks(40);
				visit.photo("zh_first_goals");
			}
			OpeningFilm.want(false);
			try (ValleyVisit visit = new ValleyVisit(context, true)) {
				visit.command("gamerule send_command_feedback false");
				visit.command("time set 6000");
				BlockPos burr = GuestKind.BURR.place;
				visit.server(p -> {
					for (ValleyFolk folk : p.level().getEntitiesOfClass(ValleyFolk.class, new AABB(burr).inflate(80.0))) {
						if (folk.id().equals("kettle")) {
							folk.teleportTo(burr.getX() + 1.5, burr.getY(), burr.getZ() + 2.0);
							folk.setNoAi(true);
						}
					}
					return true;
				});
				context.runOnClient(mc -> Greetings.clear());
				visit.stand(burr.getX() + 0.5, burr.getY(), burr.getZ() + 7.5, 180.0F, 15.0F);
				context.waitFor(mc -> said(mc), 400);
				context.waitTicks(15);
				visit.photo("zh_aside");
				context.setScreen(() -> new NotebookScreen(NotebookScreen.Tab.PEOPLE));
				context.waitTicks(5);
				int row = List.of(GuestKind.values()).indexOf(GuestKind.KETTLE);
				double[] point = context.computeOnClient(mc -> {
					double scale = mc.getWindow().getGuiScale();
					int left = (mc.getWindow().getGuiScaledWidth() - 320) / 2;
					int top = Math.max(22, (mc.getWindow().getGuiScaledHeight() - 200) / 2 + 8);
					return new double[] {(left + 17 + 12) * scale, (top + 13 + 16 + row * 15 + 4) * scale};
				});
				context.getInput().setCursorPos(point[0], point[1]);
				context.waitTicks(5);
				visit.photo("zh_people_card");
				context.setScreen(() -> null);
				// a neighbour's question, and its two answers
				visit.on(p -> {
					GuestEntity frond = Rounds.find(GuestKind.FROND);
					p.connection.teleport(frond.getX() + 2.0, frond.getY(), frond.getZ(), 90.0F, 5.0F);
					Valley.change(p, l -> l.with("friend/frond", 5));
				});
				context.waitTicks(10);
				ValleyVisit.check(visit.server(p -> Questions.askNow(p, Rounds.find(GuestKind.FROND))), "Frond asks");
				context.waitTicks(160);
				visit.photo("zh_question");
				context.setScreen(() -> null);
			}
		} finally {
			speak(context, "en_gb");
		}
	}

	private static boolean said(final Minecraft mc) {
		return mc.level.getEntitiesOfClass(ValleyFolk.class, mc.player.getBoundingBox().inflate(16.0)).stream().anyMatch(f -> Greetings.over(f.getId()) != null
			&& Greetings.over(f.getId()).getContents() instanceof TranslatableContents t && t.getKey().startsWith("aside."));
	}

	private static void speak(final ClientGameTestContext context, final String language) {
		context.runOnClient(mc -> {
			mc.getLanguageManager().setSelected(language);
			mc.getLanguageManager().onResourceManagerReload(mc.getResourceManager());
		});
	}
}
