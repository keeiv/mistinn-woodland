package life.shizune.woodland.test;

import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.world.FogEdge;
import life.shizune.woodland.world.Zone;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** What sets the two modes apart: who is at home, and who may switch creative on. Nonsense asked of the server does nothing. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandModesTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		String before = context.computeOnClient(mc -> mc.options.languageCode);
		ValleyVisit.check(said(context, "en_us").equals("New valley"), "American English falls back on British");
		ValleyVisit.check(said(context, "de_de").equals("New valley"), "so does German");
		ValleyVisit.check(said(context, "zh_cn").equals("新的山谷"), "Simplified Chinese falls back on Traditional");
		ValleyVisit.check(said(context, "ja_jp").equals("あたらしい谷"), "Japanese is its own");
		said(context, before);
		try (ValleyVisit story = new ValleyVisit(context, false)) {
			ask(context, "creative", "");
			ValleyVisit.check(story.server(ServerPlayer::gameMode) == GameType.SURVIVAL, "a story world has no creative switch");
			ask(context, "sell", "Not An Id!");
			ValleyVisit.check(context.computeOnClient(mc -> mc.getConnection() != null && mc.level != null), "an id that is none is let pass");
		}
		try (ValleyVisit free = new ValleyVisit(context, true)) {
			free.stand(0.5, 67.0, 14.5, 180.0F, 0.0F);
			context.waitTicks(60);
			ValleyVisit.check(free.server(p -> Rounds.find(GuestKind.WHORL) != null && Rounds.find(GuestKind.BURR) != null), "in a free world people are at home from the start");
			ask(context, "creative", "");
			ValleyVisit.check(free.server(ServerPlayer::gameMode) == GameType.CREATIVE, "creative is switched on");
			// up the slopes past the rim is allowed with everything in hand, but the ridge ends the world for everybody
			free.command("tp @a 16 120 124");
			context.waitTicks(20);
			ValleyVisit.check(free.server(p -> FogEdge.beyond(p, p.getX(), p.getZ()) < 0.0 && p.getZ() > 120.0), "somebody building may go up the slopes");
			free.photo("edge_slopes");
			free.command("tp @a 16 120 148");
			context.waitTicks(20);
			ValleyVisit.check(free.server(p -> p.getZ() < 130.0), "the ridge turns them round");
			ask(context, "creative", "");
			ValleyVisit.check(free.server(ServerPlayer::gameMode) == GameType.SURVIVAL, "and off again");
			free.stand(0.5, 67.0, 14.5, 180.0F, 0.0F);
			free.command("tp @a 16 90 110");
			context.waitTicks(20);
			ValleyVisit.check(free.server(p -> Zone.outside(p.getX(), p.getZ(), Zone.values().length) < 0.0), "on foot the rim is the end of the map");
			free.command("gamemode spectator @a");
			ask(context, "creative", "");
			ValleyVisit.check(free.server(ServerPlayer::gameMode) == GameType.SPECTATOR, "somebody watching stays so");
		}
	}

	/** One of the valley's words, with the game set to a language. */
	private static String said(final ClientGameTestContext context, final String language) {
		return context.computeOnClient(mc -> {
			mc.getLanguageManager().setSelected(language);
			mc.getLanguageManager().onResourceManagerReload(mc.getResourceManager());
			return I18n.get("menu.woodland.new");
		});
	}

	private static void ask(final ClientGameTestContext context, final String what, final String about) {
		context.runOnClient(mc -> ClientPlayNetworking.send(new Ask(what, about, 1)));
		context.waitTicks(10);
	}
}
