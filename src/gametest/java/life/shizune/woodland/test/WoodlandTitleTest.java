package life.shizune.woodland.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import life.shizune.woodland.client.title.Greeter;
import life.shizune.woodland.client.title.GuestBookScreen;
import life.shizune.woodland.client.title.ModeSelectScreen;
import life.shizune.woodland.client.title.Plaque;
import life.shizune.woodland.client.title.WoodlandTitleScreen;
import life.shizune.woodland.guest.GuestKind;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import org.joml.Vector2f;

/**
 * The title screen: every plaque opens what it says when it is pressed where it is seen, and the guest asked to wait is
 * the one who is there. Run on its own, it also photographs the screen in three languages, at two sizes, with each guest.
 */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandTitleTest implements FabricClientGameTest {
	/**
	 * What each plaque may open. With no valley yet, the way back to one goes on to making the first; and whoever has read
	 * the warning about other people's servers is not shown it again.
	 */
	private static final Map<String, List<Class<? extends Screen>>> OPENS = Map.of("menu.woodland.valley", List.of(SelectWorldScreen.class, ModeSelectScreen.class),
		"menu.woodland.new", List.of(ModeSelectScreen.class), "menu.woodland.friends", List.of(SafetyScreen.class, JoinMultiplayerScreen.class),
		"menu.woodland.book", List.of(GuestBookScreen.class), "menu.woodland.options", List.of(OptionsScreen.class));

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		OPENS.forEach((key, screens) -> this.press(context, key, screens));
		GuestKind before = Greeter.asked();
		for (GuestKind kind : Greeter.all()) {
			Greeter.ask(kind);
			ValleyVisit.check(Greeter.asked() == kind, kind.id() + " waits when asked to");
		}
		Greeter.ask(null);
		ValleyVisit.check(Greeter.asked() == null, "nobody waits when nobody is asked to");
		if (System.getProperty("woodland.only") != null) {
			this.photos(context);
		}
		Greeter.ask(before);
		context.setScreen(WoodlandTitleScreen::new);
		context.waitTicks(5);
	}

	private void press(final ClientGameTestContext context, final String key, final List<Class<? extends Screen>> opens) {
		context.setScreen(WoodlandTitleScreen::new);
		context.waitTicks(10);
		Vector2f at = context.computeOnClient(mc -> {
			WoodlandTitleScreen title = (WoodlandTitleScreen) mc.gui.screen();
			Plaque plaque = title.plaques().stream().filter(p -> p.key().equals(key)).findFirst().orElseThrow();
			return title.seen(plaque).mul((float) mc.getWindow().getGuiScale());
		});
		context.getInput().setCursorPos(at.x, at.y);
		context.waitTicks(3);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
		String seen = context.computeOnClient(mc -> opens.stream().anyMatch(o -> o.isInstance(mc.gui.screen())) ? "" : ", not " + mc.gui.screen());
		ValleyVisit.check(seen.isEmpty(), key + " opens " + opens.getFirst().getSimpleName() + seen);
	}

	private void photos(final ClientGameTestContext context) {
		context.getInput().setCursorPos(300, 200);
		this.look(context, GuestKind.KETTLE, "small");
		this.page(context, GuestKind.LONGREED, "small");
		context.getInput().resizeWindow(1920, 1080);
		context.getInput().setCursorPos(960, 560);
		for (GuestKind kind : Greeter.all()) {
			this.look(context, kind, kind.id());
		}
		for (String language : List.of("en_gb", "ja_jp", "zh_tw")) {
			WoodlandPhotoTest.speak(context, language);
			this.look(context, GuestKind.FROND, language);
			this.page(context, GuestKind.FROND, language);
			context.setScreen(() -> new ModeSelectScreen(null));
			context.waitTicks(10);
			take(context, "modes_" + language);
		}
		context.getInput().resizeWindow(854, 480);
	}

	private void look(final ClientGameTestContext context, final GuestKind kind, final String name) {
		context.setScreen(() -> {
			WoodlandTitleScreen title = new WoodlandTitleScreen();
			title.greet(kind);
			return title;
		});
		context.waitTicks(45);
		take(context, "title_" + name);
	}

	private void page(final ClientGameTestContext context, final GuestKind kind, final String name) {
		context.setScreen(() -> new GuestBookScreen(null, kind));
		context.waitTicks(10);
		take(context, "book_" + name);
	}

	private static void take(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("photos")));
	}
}
