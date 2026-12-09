package life.shizune.woodland.registry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import life.shizune.woodland.draw.EaselBlock;
import life.shizune.woodland.guest.Mending;
import life.shizune.woodland.home.CharmBlock;
import life.shizune.woodland.home.DisplayBlock;
import life.shizune.woodland.home.HomeBlock;
import life.shizune.woodland.home.HumBlock;
import life.shizune.woodland.home.HumSeedBlock;
import life.shizune.woodland.home.HungBlock;
import life.shizune.woodland.home.LampBlock;
import life.shizune.woodland.home.PaperWallBlock;
import life.shizune.woodland.home.SeatBlock;
import life.shizune.woodland.home.ShadowLampBlock;
import life.shizune.woodland.home.StorageBlock;
import life.shizune.woodland.home.StoveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * What people put in their homes and gardens. Everything here is kept by its id: where each piece comes from, the bench,
 * the shop or somebody passing through, is written in {@link life.shizune.woodland.guest.Goods}.
 */
public final class Furniture {
	private static final Map<String, Block> ALL = new LinkedHashMap<>();

	static {
		plain("stump_table", SoundType.WOOD, 0, 16, 12);
		seat("bark_stool", SoundType.WOOD, 12, 8, 8);
		lamp("moss_lantern", SoundType.MOSS, 14, 8, 11);
		plain("reed_mat", SoundType.WOOL, 0, 16, 1);
		plain("clay_vase", SoundType.DECORATED_POT, 0, 8, 13);
		plain("book_pile", SoundType.WOOL, 0, 12, 9);
		plain("wind_chime", SoundType.COPPER, 0, 8, 16);
		plain("leaf_screen", SoundType.GRASS, 0, 16, 16);
		ALL.put("tea_stove", WoodlandBlocks.register("tea_stove", p -> new StoveBlock(p, 14, 14),
			BlockBehaviour.Properties.of().strength(0.4F).sound(SoundType.STONE).noOcclusion().lightLevel(s -> 10)));
		plain("found_shelf", SoundType.WOOD, 0, 16, 16);
		seat("moss_cushion", SoundType.MOSS, 12, 5, 4);
		seat("indigo_cushion", SoundType.WOOL, 14, 4, 3);
		seat("rattan_chair", SoundType.WOOD, 14, 9, 9);
		seat("rust_armchair", SoundType.WOOL, 16, 8, 8);
		seat("garden_bench", SoundType.WOOD, 16, 9, 9);
		seat("mushroom_stool", SoundType.WOOL, 14, 11, 10);
		seat("acorn_stool", SoundType.WOOD, 12, 10, 10);
		plain("pale_table", SoundType.WOOD, 0, 16, 15);
		plain("tea_table", SoundType.WOOD, 0, 16, 8);
		plain("cloth_table", SoundType.WOOL, 0, 16, 15);
		plain("writing_desk", SoundType.WOOD, 0, 16, 14);
		add("tea_cabinet", p -> new StorageBlock(p, 16, 16), SoundType.WOOD);
		add("wardrobe", p -> new StorageBlock(p, 16, 32), SoundType.WOOD);
		add("curio_cabinet", p -> new StorageBlock(p, 16, 16), SoundType.WOOD);
		lamp("paper_lamp", SoundType.WOOL, 14, 10, 14);
		lamp("candle_dish", SoundType.CANDLE, 11, 8, 9);
		lamp("mushroom_lamp", SoundType.WOOL, 12, 12, 13);
		lamp("star_lamp", SoundType.LANTERN, 13, 8, 14);
		lamp("star_globe", SoundType.COPPER, 10, 12, 14);
		lamp("star_mobile", SoundType.COPPER, 11, 12, 16);
		for (String rug : List.of("rug_bell", "rug_rings", "rug_rain", "rug_petal", "rug_round", "leaf_mat", "petal_mat")) {
			plain(rug, SoundType.WOOL, 0, 16, 1);
		}
		plain("stepping_stone", SoundType.STONE, 0, 14, 1);
		for (String hung : List.of("picture_valley", "picture_bell", "picture_moth", "picture_fish", "picture_sea", "puddle_mirror")) {
			add(hung, HungBlock::new, SoundType.WOOD);
		}
		plain("fern_stand", SoundType.GRASS, 0, 10, 15);
		plain("coat_rack", SoundType.WOOD, 0, 6, 16);
		plain("umbrella_stand", SoundType.DECORATED_POT, 0, 8, 14);
		plain("fruit_bowl", SoundType.DECORATED_POT, 0, 12, 5);
		plain("toy_boat", SoundType.WOOD, 0, 10, 12);
		charm("brass_clock", SoundType.COPPER, 12, 13, CharmBlock.Charm.CLOCK);
		charm("music_box", SoundType.WOOD, 12, 8, CharmBlock.Charm.TUNE);
		charm("rain_drum", SoundType.WOOD, 12, 11, CharmBlock.Charm.DRUM);
		charm("telescope", SoundType.COPPER, 12, 15, CharmBlock.Charm.STARS);
		charm("shell_gramophone", SoundType.WOOD, 14, 16, CharmBlock.Charm.SHELL);
		charm("harmonium", SoundType.WOOD, 16, 16, CharmBlock.Charm.ORGAN);
		charm("reed_cello", SoundType.WOOD, 8, 20, CharmBlock.Charm.CELLO);
		plain("music_stand", SoundType.WOOD, 0, 12, 18);
		add("tall_bookcase", p -> new StorageBlock(p, 16, 32), SoundType.WOOD);
		plain("valley_globe", SoundType.COPPER, 0, 10, 14);
		plain("wash_stand", SoundType.WOOD, 0, 16, 16);
		add("spice_shelf", HungBlock::new, SoundType.WOOD);
		plain("stone_snail", SoundType.STONE, 0, 14, 11);
		lamp("lamp_post", SoundType.WOOD, 15, 8, 31);
		lamp("stone_lantern", SoundType.STONE, 13, 12, 16);
		lamp("pumpkin_lamp", SoundType.WOOD, 12, 12, 11);
		plain("birdbath", SoundType.STONE, 0, 14, 12);
		plain("stone_frog", SoundType.STONE, 0, 12, 11);
		plain("scarecrow", SoundType.GRASS, 0, 8, 30);
		plain("straw_hive", SoundType.GRASS, 0, 14, 14);
		plain("log_pile", SoundType.WOOD, 0, 16, 15);
		plain("planter", SoundType.WOOD, 0, 16, 8);
		plain("picnic_basket", SoundType.WOOD, 0, 12, 8);
		plain("picnic_mat", SoundType.WOOL, 0, 16, 1);
		plain("parasol", SoundType.WOOL, 0, 4, 29);
		plain("wind_vane", SoundType.WOOD, 0, 6, 16);
		plain("fish_streamer", SoundType.WOOL, 0, 4, 16);
		plain("snowman", SoundType.SNOW, 0, 12, 18);
		plain("fish_bowl", SoundType.GLASS, 0, 10, 14);
		plain("reed_cup", SoundType.GRASS, 0, 12, 11);
		plain("moth_cup", SoundType.WOOD, 0, 12, 11);
		add("kite", HungBlock::new, SoundType.WOOL);
		for (String wall : List.of("paper_wall", "paper_wall_foot", "paper_wall_head")) {
			ALL.put(wall, WoodlandBlocks.register(wall, PaperWallBlock::new, BlockBehaviour.Properties.of().strength(0.4F).sound(SoundType.WOOL).lightLevel(s -> 13)));
		}
		for (HumBlock.Part part : HumBlock.Part.values()) {
			add(part.id(), p -> new HumBlock(p, part), SoundType.STONE);
		}
		add("hum_seed", HumSeedBlock::new, SoundType.STONE);
		plain("driftwood_plank", SoundType.WOOD, 0, 16, 16);
		plain("sea_glass_pane", SoundType.GLASS, 6, 16, 16);
		seat("driftwood_bench", SoundType.WOOD, 16, 9, 8);
		seat("cedar_tub", SoundType.WOOD, 14, 10, 4);
		lamp("sea_glass_lamp", SoundType.GLASS, 14, 8, 12);
		lamp("shell_lamp", SoundType.DECORATED_POT, 14, 10, 13);
		lamp("isle_lantern", SoundType.STONE, 14, 10, 15);
		plain("bamboo_mat", SoundType.BAMBOO, 0, 16, 1);
		plain("bamboo_screen", SoundType.BAMBOO, 0, 16, 16);
		plain("station_sign", SoundType.WOOD, 0, 14, 16);
		for (String thing : Mending.THINGS) {
			boolean flat = thing.equals("ink_stone") || thing.equals("foot_warmer") || thing.equals("wave_bowl");
			plain(thing, SoundType.DECORATED_POT, thing.equals("mist_censer") ? 4 : 0, flat ? 10 : 8, thing.equals("ink_stone") ? 3 : flat ? 7 : 13);
		}
		add("easel", EaselBlock::new, SoundType.WOOD);
		shadows("shadow_lamp", 9, 7.0);
		shadows("great_shadow_lamp", 34, 9.0);
		add("display_table", p -> new DisplayBlock(p, 16, 14, 14), SoundType.WOOD);
		add("glass_case", p -> new DisplayBlock(p, 14, 16, 3), SoundType.GLASS);
	}

	private Furniture() {
	}

	/** Loads the class. */
	public static void init() {
	}

	public static Block of(final String id) {
		Block block = ALL.get(id);
		if (block == null) {
			throw new IllegalArgumentException("no such furniture as " + id);
		}
		return block;
	}

	public static List<Block> all() {
		return List.copyOf(ALL.values());
	}

	/** Those made by one class: cupboards and stands need to know which blocks they may be. */
	static List<Block> ofKind(final Class<? extends Block> kind) {
		List<Block> found = new ArrayList<>(ALL.values());
		found.removeIf(block -> !kind.isInstance(block));
		return found;
	}

	private static void add(final String id, final Function<BlockBehaviour.Properties, Block> make, final SoundType sound) {
		ALL.put(id, WoodlandBlocks.register(id, make, BlockBehaviour.Properties.of().strength(0.4F).sound(sound).noOcclusion()));
	}

	private static void plain(final String id, final SoundType sound, final int light, final int width, final int height) {
		ALL.put(id, WoodlandBlocks.register(id, p -> new HomeBlock(p, width, height), BlockBehaviour.Properties.of().strength(0.4F).sound(sound).noOcclusion().lightLevel(s -> light)));
	}

	private static void seat(final String id, final SoundType sound, final int width, final int height, final int seat) {
		add(id, p -> new SeatBlock(p, width, height, seat), sound);
	}

	private static void charm(final String id, final SoundType sound, final int width, final int height, final CharmBlock.Charm charm) {
		add(id, p -> new CharmBlock(p, width, height, charm), sound);
	}

	private static void shadows(final String id, final int many, final double reach) {
		ALL.put(id, WoodlandBlocks.register(id, p -> new ShadowLampBlock(p, many, reach), BlockBehaviour.Properties.of().strength(0.4F).sound(SoundType.WOOD).noOcclusion().lightLevel(s -> 14)));
	}

	private static void lamp(final String id, final SoundType sound, final int light, final int width, final int height) {
		ALL.put(id, WoodlandBlocks.register(id, p -> new LampBlock(p, width, height),
			BlockBehaviour.Properties.of().strength(0.4F).sound(sound).noOcclusion().lightLevel(s -> s.getValue(LampBlock.LIT) ? light : 0)));
	}
}
