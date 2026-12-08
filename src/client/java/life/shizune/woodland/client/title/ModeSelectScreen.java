package life.shizune.woodland.client.title;

import java.io.IOException;
import java.util.List;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.Story;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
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

/**
 * Asked when a valley is made, the way Mistinn: Exile asks: the story or the free valley, each on a dark card over the
 * darkened title picture. Whichever is picked goes on to whose time the valley keeps ({@link ClockSelectScreen}).
 */
public final class ModeSelectScreen extends Screen {
	public static final ResourceKey<WorldPreset> PRESET = ResourceKey.create(Registries.WORLD_PRESET, Woodland.id("valley"));
	static final int CARD_H = 124;
	private static final int CARD_W = 190;
	private static final int GAP = 14;

	private final Screen back;

	public ModeSelectScreen(final Screen back) {
		super(Component.translatable("mode.woodland.title"));
		this.back = back;
	}

	@Override
	protected void init() {
		int[] at = row(this.width, this.height);
		this.addRenderableWidget(new ChoiceCard(at[0], at[2], at[3], CARD_H, "mode.woodland.story", ChoiceCard.GOLD, () -> this.pick(false)));
		this.addRenderableWidget(new ChoiceCard(at[1], at[2], at[3], CARD_H, "mode.woodland.free", ChoiceCard.VERDIGRIS, () -> this.pick(true)));
	}

	/** Picks a mode as a click would, and goes on to the clock. */
	public void pick(final boolean free) {
		this.minecraft.gui.setScreen(new ClockSelectScreen(this, own -> create(this.minecraft, free, own)));
	}

	/** Where two cards stand side by side: both lefts, their top and their width. */
	static int[] row(final int width, final int height) {
		int card = Math.min(CARD_W, (width - GAP - 24) / 2);
		int x = (width - 2 * card - GAP) / 2;
		return new int[] {x, x + card + GAP, height / 2 - CARD_H / 2 + 6, card};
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
		backdrop(g, this.width, this.height, mouseX, mouseY);
	}

	/** The clearing behind both questions, darkened. */
	static void backdrop(final GuiGraphicsExtractor g, final int width, final int height, final int mouseX, final int mouseY) {
		WoodBackdrop.draw(g, width, height, WoodBackdrop.look(mouseX, width), WoodBackdrop.look(mouseY, height));
		g.fill(0, 0, width, height, 0x70080A0E);
	}

	/** The question over the cards, and a word about it under them. */
	static void words(final GuiGraphicsExtractor g, final Font font, final int width, final int height, final Component title, final Component hint) {
		int top = row(width, height)[2];
		g.text(font, title, (width - font.width(title)) / 2, top - 22, 0xFFE4DED0, true);
		g.text(font, hint, (width - font.width(hint)) / 2, top + CARD_H + 10, 0xFF8E887C, false);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		words(g, this.font, this.width, this.height, this.title, Component.translatable("mode.woodland.hint"));
	}
}
