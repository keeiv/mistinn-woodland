package life.shizune.woodland.registry;

import java.util.List;
import java.util.function.Function;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.block.DeskBlock;
import life.shizune.woodland.block.HomeBlock;
import life.shizune.woodland.block.VerdigrisBellBlock;
import life.shizune.woodland.block.WorkbenchBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** The mod's blocks: the bell, the desk and the workbench, which belong to the valley, and what people make for their homes. */
public final class WoodlandBlocks {
	/** 銅綠鐘: the bell under the bent tree. */
	public static final Block VERDIGRIS_BELL = register("verdigris_bell", VerdigrisBellBlock::new, fixed(SoundType.COPPER));
	/** 記名桌: the desk in the House of Names, where a word is written down and comes back. */
	public static final Block NAME_DESK = register("name_desk", DeskBlock::new, fixed(SoundType.WOOD));
	/** 年輪的工作檯: where things are made, out of the pouch, as many at a time as there is wood for. */
	public static final Block WORKBENCH = register("workbench", WorkbenchBlock::new, fixed(SoundType.WOOD));

	public static final Block STUMP_TABLE = home("stump_table", SoundType.WOOD, 0, 16, 12);
	public static final Block BARK_STOOL = home("bark_stool", SoundType.WOOD, 0, 12, 8);
	public static final Block MOSS_LANTERN = home("moss_lantern", SoundType.MOSS, 14, 8, 11);
	public static final Block REED_MAT = home("reed_mat", SoundType.WOOL, 0, 16, 1);
	public static final Block CLAY_VASE = home("clay_vase", SoundType.DECORATED_POT, 0, 8, 13);
	public static final Block BOOK_PILE = home("book_pile", SoundType.WOOL, 0, 12, 9);
	public static final Block WIND_CHIME = home("wind_chime", SoundType.COPPER, 0, 8, 16);
	public static final Block LEAF_SCREEN = home("leaf_screen", SoundType.GRASS, 0, 16, 16);
	public static final Block TEA_STOVE = home("tea_stove", SoundType.STONE, 10, 14, 14);
	public static final Block FOUND_SHELF = home("found_shelf", SoundType.WOOD, 0, 16, 16);

	/** Everything made for a home, in the order the workbench lists it. */
	public static final List<Block> HOME = List.of(STUMP_TABLE, BARK_STOOL, MOSS_LANTERN, REED_MAT, CLAY_VASE, BOOK_PILE, WIND_CHIME, LEAF_SCREEN, TEA_STOVE,
		FOUND_SHELF);

	private WoodlandBlocks() {
	}

	/** Loads the class. */
	public static void init() {
	}

	private static BlockBehaviour.Properties fixed(final SoundType sound) {
		return BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).sound(sound).noOcclusion();
	}

	private static Block home(final String name, final SoundType sound, final int light, final int width, final int height) {
		return register(name, p -> new HomeBlock(p, width, height), BlockBehaviour.Properties.of().strength(0.4F).sound(sound).noOcclusion().lightLevel(s -> light));
	}

	private static Block register(final String name, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Woodland.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}
}
