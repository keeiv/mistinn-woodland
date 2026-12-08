package life.shizune.woodland.client.title;

import java.io.IOException;
import java.util.List;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.Story;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.FileUtil;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPreset;

/** Asked when a valley is made: the story or the free valley, and which clock it keeps. */
public final class ModeSelectScreen extends Screen {
	public static final ResourceKey<WorldPreset> PRESET = ResourceKey.create(Registries.WORLD_PRESET, Woodland.id("valley"));
	private static final int CARD_W = 190;
	private static final int CARD_H = 144;
	private static final int GAP = 16;

	private final Screen back;
	private boolean ownClock;

	public ModeSelectScreen(final Screen back) {
		super(Component.translatable("mode.woodland.title"));
		this.back = back;
	}

	@Override
	protected void init() {
		int card = Math.min(CARD_W, (this.width - GAP - 24) / 2);
		int x = (this.width - 2 * card - GAP) / 2;
		int y = this.height / 2 - CARD_H / 2 - 12;
		this.addRenderableWidget(new ChoiceCard(x, y, card, CARD_H, Component.translatable("mode.woodland.story"), Component.translatable("mode.woodland.story.desc"),
			"valley", 0x3F8F78, () -> create(this.minecraft, false, this.ownClock)));
		this.addRenderableWidget(new ChoiceCard(x + card + GAP, y, card, CARD_H, Component.translatable("mode.woodland.free"),
			Component.translatable("mode.woodland.free.desc"), "new", 0xE0913A, () -> create(this.minecraft, true, this.ownClock)));
		this.addRenderableWidget(new MenuButton(x, y + CARD_H + 12, 2 * card + GAP, this.clock(), () -> {
			this.ownClock = !this.ownClock;
			this.rebuildWidgets();
		}));
		this.addRenderableWidget(new MenuButton(x, y + CARD_H + 36, 120, Component.translatable("gui.back"), this::onClose));
	}

	private Component clock() {
		return Component.translatable(this.ownClock ? "clock.woodland.own" : "clock.woodland.forest");
	}

	/** Makes a valley and goes there. */
	public static void create(final Minecraft mc, final boolean free, final boolean ownClock) {
		String title = Component.translatable(free ? "mode.woodland.free" : "mode.woodland.story").getString();
		try {
			String folder = FileUtil.findAvailableName(mc.getLevelSource().getBaseDir(), title, "");
			WorldDataConfiguration config = new WorldDataConfiguration(new DataPackConfig(List.of("vanilla"), List.of()), WorldDataConfiguration.DEFAULT.enabledFeatures());
			LevelSettings settings = new LevelSettings(title, GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), free, config);
			// read by the new world's server when it first starts
			Story.choose(new Story.Choice(free, ownClock));
			mc.createWorldOpenFlows().createFreshLevel(folder, settings, WorldOptions.defaultWithRandomSeed(),
				registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(PRESET).value().createWorldDimensions(), mc.gui.screen());
		} catch (IOException error) {
			Woodland.LOGGER.warn("Could not make the valley's save", error);
			SystemToast.onWorldAccessFailure(mc, title);
		}
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.back);
	}

	@Override
	protected void extractPanorama(final GuiGraphicsExtractor g, final float a) {
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		WoodBackdrop.draw(g, this.width, this.height, WoodBackdrop.look(mouseX, this.width), WoodBackdrop.look(mouseY, this.height));
		g.fill(0, 0, this.width, this.height, 0x60081212);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		g.centeredText(this.font, this.title, this.width / 2, this.height / 2 - CARD_H / 2 - 32, 0xFFEDE6D0);
	}
}
