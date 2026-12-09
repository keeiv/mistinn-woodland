package life.shizune.woodland;

import life.shizune.woodland.draw.Drawing;
import life.shizune.woodland.garden.Glimmer;
import life.shizune.woodland.guest.Callers;
import life.shizune.woodland.guest.Contest;
import life.shizune.woodland.guest.Errands;
import life.shizune.woodland.guest.Gestures;
import life.shizune.woodland.guest.Happenings;
import life.shizune.woodland.guest.Journal;
import life.shizune.woodland.guest.Post;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.guest.Story;
import life.shizune.woodland.home.PaintBox;
import life.shizune.woodland.nature.Lanterns;
import life.shizune.woodland.nature.Nature;
import life.shizune.woodland.nature.Shaking;
import life.shizune.woodland.nature.Stars;
import life.shizune.woodland.registry.WoodlandBlocks;
import life.shizune.woodland.registry.WoodlandEntities;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.time.Sky;
import life.shizune.woodland.world.FogEdge;
import life.shizune.woodland.world.Groundcover;
import life.shizune.woodland.world.IsleGenerator;
import life.shizune.woodland.world.Isles;
import life.shizune.woodland.world.Keepsafe;
import life.shizune.woodland.world.Nook;
import life.shizune.woodland.world.Renewal;
import life.shizune.woodland.world.ValleyBiomes;
import life.shizune.woodland.world.ValleyGenerator;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 霧宿：森語. A valley in the old mist wood, a bell that has lost its heart, and the words the forest lent away. */
public final class Woodland implements ModInitializer {
	public static final String ID = "woodland";
	public static final Logger LOGGER = LoggerFactory.getLogger(ID);

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	@Override
	public void onInitialize() {
		Drawing.init();
		WoodlandBlocks.init();
		WoodlandItems.init();
		WoodlandEntities.init();
		WoodlandSounds.init();
		Registry.register(BuiltInRegistries.BIOME_SOURCE, id("valley"), ValleyBiomes.CODEC);
		Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("valley"), ValleyGenerator.CODEC);
		Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("adrift"), IsleGenerator.CODEC);
		Valley.init();
		Almanac.init();
		Keepsafe.init();
		FogEdge.init();
		Renewal.init();
		Isles.init();
		Nook.init();
		Sky.init();
		Groundcover.init();
		Nature.init();
		Errands.init();
		Gestures.init();
		PaintBox.init();
		Shaking.init();
		Lanterns.init();
		Contest.init();
		Happenings.init();
		Journal.init();
		Glimmer.init();
		Post.init();
		Rounds.init();
		Callers.init();
		Stars.init();
		Story.init();
	}
}
