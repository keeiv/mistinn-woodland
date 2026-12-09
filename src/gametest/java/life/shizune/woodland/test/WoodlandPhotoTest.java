package life.shizune.woodland.test;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import life.shizune.woodland.client.notebook.NotebookScreen;
import life.shizune.woodland.client.title.HydrogenIntroScreen;
import life.shizune.woodland.client.title.IntroScreen;
import life.shizune.woodland.client.title.ModeSelectScreen;
import life.shizune.woodland.client.title.TeahouseIntroScreen;
import life.shizune.woodland.client.title.WoodlandTitleScreen;
import life.shizune.woodland.guest.Caller;
import life.shizune.woodland.guest.Errands;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.House;
import life.shizune.woodland.world.ValleyShape;
import life.shizune.woodland.world.Works;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Pictures to look at: every screen in the three languages, every place, everybody at home, the hours and the weather. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandPhotoTest implements FabricClientGameTest {
	private static final List<String> LANGUAGES = List.of("en_gb", "ja_jp", "zh_tw");
	private static final int G = ValleyShape.GROUND;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass()) || System.getProperty("woodland.only") == null) {
			return;
		}
		context.runOnClient(mc -> mc.options.renderDistance().set(12));
		context.waitTicks(40);
		take(context, "title_small");
		context.getInput().resizeWindow(1920, 1080);
		for (String language : LANGUAGES) {
			speak(context, language);
			this.still(context, () -> new WoodlandTitleScreen(), "title_" + language, 40);
			this.still(context, () -> new ModeSelectScreen(null), "modes_" + language, 5);
			context.runOnClient(mc -> ((ModeSelectScreen) mc.gui.screen()).pick(false));
			context.waitTicks(5);
			take(context, "clock_" + language);
		}
		context.runOnClient(mc -> IntroScreen.freeze(3.2F));
		this.still(context, () -> new TeahouseIntroScreen(() -> { }), "intro_teahouse", 5);
		context.runOnClient(mc -> IntroScreen.freeze(3.5F));
		this.still(context, () -> new HydrogenIntroScreen(() -> { }), "intro_hydrogen", 5);
		context.runOnClient(mc -> IntroScreen.freeze(null));
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamemode spectator @a");
			visit.command("time set 3500");
			context.runOnClient(mc -> mc.gui.hud.toggle());
			this.places(context, visit);
			context.runOnClient(mc -> mc.gui.hud.toggle());
			visit.on(player -> {
				int i = 0;
				for (Species species : Species.all()) {
					if (i++ % 3 != 0) {
						Valley.change(player.level().getServer(), valley -> valley.with("name/" + species.id()));
					}
				}
			});
			for (String language : LANGUAGES) {
				speak(context, language);
				this.screens(context, visit, language);
			}
		} finally {
			context.getInput().resizeWindow(854, 480);
		}
	}

	private void places(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.stand(-2.5, G + 2.2, 13.5, 188.0F, 0.0F);
		visit.photo("look_bell_tree");
		visit.stand(54.5, G + 5, -22.5, 190.0F, 0.0F);
		visit.photo("look_fall");
		visit.stand(70.5, G + 12, 34.5, -20.0F, 25.0F);
		visit.photo("look_marsh");
		visit.on(player -> {
			Works.BRIDGE.build(player.level());
			Works.LAMPS.build(player.level());
			Works.BOWER.build(player.level());
		});
		visit.stand(47.5, G + 5, 12.5, 180.0F, 18.0F);
		visit.photo("look_bridge");
		visit.command("weather rain");
		visit.stand(0.5, G + 3, 22.5, 180.0F, 6.0F);
		context.waitTicks(120);
		visit.photo("look_rain");
		visit.command("weather clear");
		visit.command("time set 13600");
		visit.stand(5.5, G + 3, 15.5, 150.0F, 15.0F);
		context.waitTicks(900);
		visit.photo("look_tea");
		visit.stand(0.5, G + 2.4, 14.8, 180.0F, 14.0F);
		visit.photo("look_tea_seat");
		visit.command("time set 3500");
		// last, when everything far off has been drawn
		visit.stand(0.5, G + 26, 46.5, 180.0F, 28.0F);
		visit.photo("look_valley");
		home(context, visit);
	}

	/** The cottage with every room on it, and before that its one big room, lived in. */
	private static void home(final ClientGameTestContext context, final ValleyVisit visit) {
		int plain = House.with(House.with(House.with(House.with(1, 0, 2), 1, 2), 3, 1), 4, 3);
		visit.on(p -> {
			House.SITE.rebuild(p.level(), 0, plain);
			Map<BlockPos, String> things = new LinkedHashMap<>();
			things.put(new BlockPos(14, 67, -16), "tall_bookcase");
			things.put(new BlockPos(15, 67, -16), "harmonium");
			things.put(new BlockPos(16, 67, -16), "reed_cello");
			things.put(new BlockPos(17, 67, -16), "shell_gramophone");
			things.put(new BlockPos(18, 67, -16), "tea_cabinet");
			things.put(new BlockPos(19, 67, -16), "wash_stand");
			things.put(new BlockPos(20, 67, -16), "tea_stove");
			things.put(new BlockPos(19, 69, -16), "spice_shelf");
			things.put(new BlockPos(16, 69, -16), "picture_valley");
			things.put(new BlockPos(17, 67, -14), "tea_table");
			things.put(new BlockPos(17, 67, -13), "indigo_cushion");
			things.put(new BlockPos(16, 67, -14), "moss_cushion");
			things.put(new BlockPos(19, 67, -13), "mushroom_lamp");
			things.put(new BlockPos(20, 67, -12), "fern_stand");
			things.put(new BlockPos(20, 67, -14), "valley_globe");
			things.forEach((at, id) -> p.level().setBlockAndUpdate(at, Furniture.of(id).defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)));
		});
		visit.command("fill 13 67 -17 22 68 -9 air replace chest");
		visit.stand(17.5, 67.4, -10.6, 180.0F, 14.0F);
		context.waitTicks(40);
		visit.photo("look_room");
		for (Caller who : Caller.values()) {
			visit.on(p -> {
				Valley.change(p.level().getServer(), l -> l.with("settled/" + who.id()));
				who.nook().site.rebuild(p.level(), 0, 1);
				Vec3 door = Vec3.atBottomCenterOf(who.nook().door());
				Vec3 eye = WoodlandCallerTest.clear(p, door.add(0.0, 1.5, 0.0), door.subtract(Vec3.atBottomCenterOf(who.nook().site.middle())).multiply(1.0, 0.0, 1.0).normalize());
				Vec3 look = door.subtract(eye);
				p.connection.teleport(eye.x, eye.y, eye.z, (float) Math.toDegrees(Math.atan2(-look.x, look.z)), 8.0F);
			});
			context.waitTicks(140);
			visit.photo("look_nook_" + who.id());
		}
		visit.on(p -> House.SITE.rebuild(p.level(), plain, House.with(House.with(House.with(House.with(House.MOST, 0, 1), 1, 4), 2, 4), 4, 3)));
		visit.stand(11.5, 71.5, 4.5, 203.0F, 12.0F);
		context.waitTicks(60);
		visit.photo("look_house");
	}

	private void screens(final ClientGameTestContext context, final ValleyVisit visit, final String language) {
		visit.stand(GuestKind.BURR.place.getX() + 0.5, GuestKind.BURR.place.getY(), GuestKind.BURR.place.getZ() + 3.5, 180.0F, 10.0F);
		context.waitTicks(60);
		visit.on(player -> Errands.talk(player, Rounds.find(GuestKind.BURR)));
		context.waitTicks(120);
		visit.photo("screen_talk_" + language);
		context.setScreen(() -> null);
		visit.on(Errands::openShop);
		context.waitTicks(10);
		visit.photo("screen_shop_" + language);
		visit.on(Errands::openBench);
		context.waitTicks(10);
		visit.photo("screen_bench_" + language);
		for (NotebookScreen.Tab tab : NotebookScreen.tabs()) {
			this.still(context, () -> new NotebookScreen(tab), "screen_" + tab.name().toLowerCase(Locale.ROOT) + "_" + language, 5);
		}
		context.setScreen(() -> null);
	}

	private void still(final ClientGameTestContext context, final Supplier<Screen> screen, final String name, final int ticks) {
		context.setScreen(screen);
		context.waitTicks(ticks);
		take(context, name);
	}

	private static void take(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("photos")));
	}

	static void speak(final ClientGameTestContext context, final String language) {
		context.runOnClient(mc -> {
			mc.options.languageCode = language;
			mc.getLanguageManager().setSelected(language);
			mc.getLanguageManager().onResourceManagerReload(mc.getResourceManager());
		});
		context.waitTicks(5);
	}
}
