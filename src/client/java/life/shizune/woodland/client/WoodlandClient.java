package life.shizune.woodland.client;

import com.mojang.blaze3d.platform.InputConstants;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.client.film.OpeningFilm;
import life.shizune.woodland.client.notebook.NotebookScreen;
import life.shizune.woodland.client.render.BackLayer;
import life.shizune.woodland.client.render.BoatRenderer;
import life.shizune.woodland.client.render.ClothItemRenderer;
import life.shizune.woodland.client.render.ClothRenderer;
import life.shizune.woodland.client.render.DisplayRenderer;
import life.shizune.woodland.client.render.Drawings;
import life.shizune.woodland.client.render.FloatRenderer;
import life.shizune.woodland.client.render.GuestRenderer;
import life.shizune.woodland.client.render.MistlingRenderer;
import life.shizune.woodland.client.render.ShadowLampRenderer;
import life.shizune.woodland.client.render.ShadowRenderer;
import life.shizune.woodland.client.render.WildRenderer;
import life.shizune.woodland.client.screen.BellTuneScreen;
import life.shizune.woodland.client.screen.BrewScreen;
import life.shizune.woodland.client.screen.DrawScreen;
import life.shizune.woodland.client.screen.GestureScreen;
import life.shizune.woodland.client.screen.IsleScreen;
import life.shizune.woodland.client.screen.MistlingScreen;
import life.shizune.woodland.client.screen.ShopScreen;
import life.shizune.woodland.client.screen.TalkScreen;
import life.shizune.woodland.client.screen.TuneScreen;
import life.shizune.woodland.client.screen.WriteScreen;
import life.shizune.woodland.guest.Gesture;
import life.shizune.woodland.guest.Goods;
import life.shizune.woodland.guest.Kitchen;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandEntities;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Season;
import life.shizune.woodland.time.Turning;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import org.jspecify.annotations.Nullable;

/** The client's side of the valley. */
public final class WoodlandClient implements ClientModInitializer {
	private static final KeyMapping.Category KEYS = KeyMapping.Category.register(Woodland.id("keys"));
	public static final KeyMapping NOTEBOOK = new KeyMapping("key.woodland.notebook", InputConstants.KEY_N, KEYS);

	public static final KeyMapping GESTURES = new KeyMapping("key.woodland.gestures", InputConstants.KEY_G, KEYS);

	private static @Nullable Season drawn;

	@Override
	public void onInitializeClient() {
		KeyMappingHelper.registerKeyMapping(NOTEBOOK);
		KeyMappingHelper.registerKeyMapping(GESTURES);
		GuestRenderer.layers();
		EntityRenderers.register(WoodlandEntities.GUEST, GuestRenderer::new);
		EntityRenderers.register(WoodlandEntities.CALLER, GuestRenderer::new);
		EntityRenderers.register(WoodlandEntities.WILD, WildRenderer::new);
		EntityRenderers.register(WoodlandEntities.SHADOW, ShadowRenderer::new);
		EntityRenderers.register(WoodlandEntities.BOAT, BoatRenderer::new);
		EntityRenderers.register(WoodlandEntities.FLOAT, FloatRenderer::new);
		EntityRenderers.register(WoodlandEntities.MISTLING, MistlingRenderer::new);
		EntityRenderers.register(WoodlandEntities.SEAT, NoopRenderer::new);
		BlockEntityRenderers.register(WoodlandEntities.DISPLAY, DisplayRenderer::new);
		BlockEntityRenderers.register(WoodlandEntities.CLOTH, ClothRenderer::new);
		SpecialModelRenderers.ID_MAPPER.put(Woodland.id("cloth"), ClothItemRenderer.Unbaked.CODEC);
		BlockEntityRenderers.register(WoodlandEntities.SHADOW_LAMP, ShadowLampRenderer::new);
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatar) {
				helper.register(new BackLayer<>(avatar, context));
			}
		});
		LevelRenderEvents.COLLECT_SUBMITS.register(Heavens::submit);
		LevelRenderEvents.COLLECT_SUBMITS.register(FarLight::submit);
		Hud.init();
		Colours.init();
		ClientPlayNetworking.registerGlobalReceiver(Show.TYPE, (show, context) -> show(context.client(), show));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
			Hud.clear();
			Mist.clear();
			mc.execute(Poses::clear);
			mc.execute(OpeningFilm::forget);
			mc.execute(Greetings::clear);
			mc.execute(Notices::clear);
			mc.execute(FarBell::clear);
			mc.execute(Drawings::clear);
			Turning.look(null);
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null || mc.player == null) {
				return;
			}
			Valley.see(Valley.of(mc.level));
			OpeningFilm.tick(mc);
			Greetings.tick(mc);
			FarBell.tick(mc);
			season(mc);
			Umbrellas.tick(mc.player);
			Poses.tick(mc);
			while (GESTURES.consumeClick()) {
				mc.gui.setScreen(new GestureScreen());
			}
			while (NOTEBOOK.consumeClick()) {
				mc.gui.setScreen(new NotebookScreen());
			}
		});
	}

	/** The land is drawn anew when the season turns. */
	private static void season(final Minecraft mc) {
		Turning.look(mc.level);
		if (Turning.now() != drawn) {
			drawn = Turning.now();
			mc.levelExtractor.allChanged();
		}
		if (!mc.isPaused()) {
			Drift.tick(mc.level, mc.player);
		}
	}

	private static void show(final Minecraft mc, final Show show) {
		switch (show.what()) {
			case Show.TALK -> mc.gui.setScreen(new TalkScreen(show.about(), show.lines(), show.options()));
			case Show.SHOP -> mc.gui.setScreen(ShopScreen.shop(show.about(), show.options()));
			case Show.BENCH -> mc.gui.setScreen(ShopScreen.make("bench", Goods.RECIPES));
			case Show.STOVE -> mc.gui.setScreen(ShopScreen.make("stove", Kitchen.DISHES));
			case Show.HOUSE -> mc.gui.setScreen(new NotebookScreen(NotebookScreen.Tab.HOME));
			case Show.LETTER -> mc.gui.setScreen(NotebookScreen.letter(show.about(), show.options()));
			case Show.WORD -> Hud.word(show.about());
			case Show.REACH -> Hud.reach(show.about());
			case Show.FOG -> Hud.turned(show.about().isEmpty());
			case Show.WRITE -> mc.gui.setScreen(new WriteScreen());
			case Show.BELLTUNE -> mc.gui.setScreen(new BellTuneScreen(show.about()));
			case Show.EASEL -> mc.gui.setScreen(new DrawScreen(show.about()));
			case Show.GESTURE -> Poses.start(mc, Gesture.byId(show.about()), Integer.parseInt(show.options().getFirst()));
			case Show.ISLES -> mc.gui.setScreen(new IsleScreen());
			case Show.TUNE -> mc.gui.setScreen(new TuneScreen(show.about(), show.options()));
			case Show.BREW -> mc.gui.setScreen(new BrewScreen());
			case Show.SPARK -> Sparks.open(mc, show.options());
			case Show.MISTLING -> mc.gui.setScreen(new MistlingScreen());
			case Show.NOTICE -> show.lines().forEach(Notices::add);
			case Show.TALE -> {
				if (!OpeningFilm.takes(show)) {
					Hud.tell(show);
				}
			}
			default -> Woodland.LOGGER.warn("The server asked to show {}, which this version does not know", show.what());
		}
	}

	/** Whether a tale is still being told over the world (for tests). */
	public static boolean telling() {
		return Hud.telling();
	}
}
