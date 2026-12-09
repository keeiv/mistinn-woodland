package life.shizune.woodland.test;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.title.ModeSelectScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.impl.client.gametest.threading.ThreadingImpl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * A valley made the way a player makes one, from the choice of modes, and left the way the test framework leaves its
 * own worlds.
 */
@SuppressWarnings("UnstableApiUsage")
final class ValleyVisit implements AutoCloseable {
	private static final int OPENING = 2400;
	private final ClientGameTestContext context;
	private final @Nullable MinecraftServer far;
	private final @Nullable TestDedicatedServerConnection line;

	ValleyVisit(final ClientGameTestContext context, final boolean free) {
		this.context = context;
		this.far = null;
		this.line = null;
		context.runOnClient(mc -> ModeSelectScreen.create(mc, free, false));
		context.waitFor(mc -> mc.player != null && mc.level != null && mc.gui.screen() == null, OPENING);
		context.waitTicks(40);
	}

	/** A valley on a dedicated server, joined over the line. */
	ValleyVisit(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		this.context = context;
		this.far = server.computeOnServer(s -> s);
		this.line = server.connect();
		context.waitFor(mc -> mc.player != null && mc.level != null && mc.gui.screen() == null, OPENING);
		context.waitTicks(40);
	}

	/** A valley that is already among the saves. */
	ValleyVisit(final ClientGameTestContext context, final String world) {
		this.context = context;
		this.far = null;
		this.line = null;
		context.runOnClient(mc -> mc.createWorldOpenFlows().openWorld(world, () -> {
			throw new AssertionError("the world would not open");
		}));
		context.waitFor(mc -> mc.player != null && mc.level != null && mc.gui.screen() == null, OPENING);
		context.waitTicks(40);
	}

	/** Something done on the server's own thread, with the one player there; a failure in it fails the test. */
	<T> T server(final Function<ServerPlayer, T> what) {
		CompletableFuture<T> done = new CompletableFuture<>();
		this.context.runOnClient(mc -> {
			MinecraftServer server = this.far == null ? mc.getSingleplayerServer() : this.far;
			server.execute(() -> {
				try {
					done.complete(what.apply(server.getPlayerList().getPlayers().getFirst()));
				} catch (RuntimeException | AssertionError e) {
					done.completeExceptionally(e);
				}
			});
		});
		this.context.waitFor(mc -> done.isDone(), 400);
		return done.join();
	}

	void on(final Consumer<ServerPlayer> what) {
		this.server(player -> {
			what.accept(player);
			return true;
		});
	}

	void command(final String command) {
		this.on(player -> player.level().getServer().getCommands().performPrefixedCommand(player.level().getServer().createCommandSourceStack(), command));
	}

	/** Stands somewhere and looks; waits for what is there to be drawn. */
	void stand(final double x, final double y, final double z, final float yaw, final float pitch) {
		this.on(player -> player.connection.teleport(x, y, z, yaw, pitch));
		this.context.waitTicks(30);
		this.context.waitFor(mc -> mc.levelRenderer.hasRenderedAllSections(), 1200);
		this.context.waitTicks(5);
	}

	void photo(final String name) {
		this.context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("photos")));
	}

	static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Woodland.LOGGER.info("[woodland test] ok: {}", what);
	}

	@Override
	public void close() {
		if (this.line != null) {
			this.line.close();
			return;
		}
		this.context.runOnClient(mc -> {
			mc.level.disconnect(Component.translatable("menu.savingLevel"));
			mc.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")), false);
		});
		this.context.waitFor((final Minecraft mc) -> !ThreadingImpl.isServerRunning && mc.level == null, 1200);
		this.context.waitTicks(2);
		this.context.setScreen(TitleScreen::new);
	}
}
