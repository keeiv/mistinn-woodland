package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Stream;
import life.shizune.woodland.garden.FlowerBlock;
import life.shizune.woodland.garden.Hue;
import life.shizune.woodland.item.SpeciesItem;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.Plants;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** What can be made at the bench, and what the stall sells. */
public final class Goods {
	/** Something made at the bench: what comes of it, how many, what goes into it, and whether it has to be found out first. */
	public record Recipe(Item result, int many, Map<Item, Integer> needs, boolean found) {
		private Recipe(final Item result, final int many, final Map<Item, Integer> needs) {
			this(result, many, needs, false);
		}

		/** Whether somebody knows how: most things anybody does, some only who has read it out of a bottle. */
		public boolean known(final Ledger person) {
			return !this.found || person.has("recipe/" + id(this.result));
		}

		/** Whether it is made of star shards; only one who passes through knows how. */
		public boolean ofStars() {
			return this.needs.containsKey(WoodlandItems.STAR_SHARD);
		}
	}

	/** Something in the shop, from the size of shop it needs (see {@link life.shizune.woodland.world.Store}). */
	public record Ware(Item item, int many, int price, int stage) {
		private Ware(final Item item, final int many, final int price) {
			this(item, many, price, 0);
		}
	}

	public static final List<Recipe> RECIPES = List.of(
		new Recipe(Furniture.of("stump_table").asItem(), 1, Map.of(WoodlandItems.BRANCH, 4)),
		new Recipe(Furniture.of("bark_stool").asItem(), 1, Map.of(WoodlandItems.BRANCH, 2)),
		new Recipe(Furniture.of("moss_lantern").asItem(), 1, Map.of(WoodlandItems.RIVER_CLAY, 1, WoodlandItems.DRY_REED, 1)),
		new Recipe(Furniture.of("reed_mat").asItem(), 2, Map.of(WoodlandItems.DRY_REED, 2)),
		new Recipe(Furniture.of("clay_vase").asItem(), 1, Map.of(WoodlandItems.RIVER_CLAY, 2)),
		new Recipe(Furniture.of("book_pile").asItem(), 1, Map.of(WoodlandItems.DRY_REED, 3)),
		new Recipe(Furniture.of("wind_chime").asItem(), 1, Map.of(WoodlandItems.PEBBLE, 2, WoodlandItems.DRY_REED, 1)),
		new Recipe(Furniture.of("leaf_screen").asItem(), 1, Map.of(WoodlandItems.BRANCH, 2, WoodlandItems.DRY_REED, 2)),
		new Recipe(Furniture.of("tea_stove").asItem(), 1, Map.of(WoodlandItems.RIVER_CLAY, 4, WoodlandItems.PEBBLE, 4)),
		new Recipe(Furniture.of("found_shelf").asItem(), 1, Map.of(WoodlandItems.BRANCH, 5)),
		new Recipe(Furniture.of("moss_cushion").asItem(), 1, Map.of(WoodlandItems.DRY_REED, 2)),
		new Recipe(Furniture.of("pale_table").asItem(), 1, Map.of(WoodlandItems.BRANCH, 5)),
		new Recipe(Furniture.of("garden_bench").asItem(), 1, Map.of(WoodlandItems.BRANCH, 5, WoodlandItems.PEBBLE, 1)),
		new Recipe(Furniture.of("candle_dish").asItem(), 2, Map.of(WoodlandItems.RIVER_CLAY, 1, WoodlandItems.DRY_REED, 1)),
		new Recipe(Furniture.of("stepping_stone").asItem(), 4, Map.of(WoodlandItems.PEBBLE, 3)),
		new Recipe(Furniture.of("fern_stand").asItem(), 1, Map.of(WoodlandItems.RIVER_CLAY, 1, WoodlandItems.DRY_REED, 2)),
		new Recipe(Furniture.of("rattan_chair").asItem(), 1, Map.of(WoodlandItems.DRY_REED, 6, WoodlandItems.BRANCH, 2), true),
		new Recipe(Furniture.of("indigo_cushion").asItem(), 1, Map.of(WoodlandItems.DRY_REED, 4), true),
		new Recipe(Furniture.of("mushroom_stool").asItem(), 1, Map.of(WoodlandItems.RIVER_CLAY, 4), true),
		new Recipe(Furniture.of("acorn_stool").asItem(), 1, Map.of(WoodlandItems.BRANCH, 4), true),
		new Recipe(Furniture.of("tea_table").asItem(), 1, Map.of(WoodlandItems.BRANCH, 4, WoodlandItems.RIVER_CLAY, 2), true),
		new Recipe(Furniture.of("writing_desk").asItem(), 1, Map.of(WoodlandItems.BRANCH, 7), true),
		new Recipe(Furniture.of("paper_lamp").asItem(), 1, Map.of(WoodlandItems.DRY_REED, 4, WoodlandItems.BRANCH, 1), true),
		new Recipe(Furniture.of("mushroom_lamp").asItem(), 1, Map.of(WoodlandItems.RIVER_CLAY, 4, WoodlandItems.DRY_REED, 1), true),
		new Recipe(Furniture.of("leaf_mat").asItem(), 2, Map.of(WoodlandItems.DRY_REED, 3), true),
		new Recipe(Furniture.of("petal_mat").asItem(), 2, Map.of(WoodlandItems.DRY_REED, 3), true),
		new Recipe(Furniture.of("toy_boat").asItem(), 1, Map.of(WoodlandItems.BRANCH, 3, WoodlandItems.DRY_REED, 1), true),
		new Recipe(Furniture.of("umbrella_stand").asItem(), 1, Map.of(WoodlandItems.RIVER_CLAY, 3, WoodlandItems.DRY_REED, 1), true),
		new Recipe(Furniture.of("coat_rack").asItem(), 1, Map.of(WoodlandItems.BRANCH, 4), true),
		new Recipe(Furniture.of("fruit_bowl").asItem(), 1, Map.of(WoodlandItems.RIVER_CLAY, 4), true),
		new Recipe(Furniture.of("stone_snail").asItem(), 1, Map.of(WoodlandItems.PEBBLE, 8), true),
		new Recipe(Furniture.of("rain_drum").asItem(), 1, Map.of(WoodlandItems.BRANCH, 4, WoodlandItems.RIVER_CLAY, 2), true),
		new Recipe(Furniture.of("puddle_mirror").asItem(), 1, Map.of(WoodlandItems.PEBBLE, 4, WoodlandItems.RIVER_CLAY, 2), true),
		new Recipe(Furniture.of("star_mobile").asItem(), 1, Map.of(WoodlandItems.STAR_SHARD, 3, WoodlandItems.BRANCH, 1), true),
		new Recipe(Furniture.of("star_lamp").asItem(), 1, Map.of(WoodlandItems.STAR_SHARD, 4, WoodlandItems.RIVER_CLAY, 2), true),
		new Recipe(Furniture.of("star_globe").asItem(), 1, Map.of(WoodlandItems.STAR_SHARD, 6, WoodlandItems.BRANCH, 2), true),
		new Recipe(Furniture.of("telescope").asItem(), 1, Map.of(WoodlandItems.STAR_SHARD, 8, WoodlandItems.BRANCH, 4), true),
		new Recipe(Furniture.of("paper_wall").asItem(), 4, Map.of(WoodlandItems.DRY_REED, 4, WoodlandItems.BRANCH, 1)),
		new Recipe(Furniture.of("paper_wall_foot").asItem(), 4, Map.of(WoodlandItems.DRY_REED, 4, WoodlandItems.BRANCH, 2)),
		new Recipe(Furniture.of("paper_wall_head").asItem(), 4, Map.of(WoodlandItems.DRY_REED, 4, WoodlandItems.BRANCH, 2)),
		new Recipe(WoodlandItems.BACKS.get("back_wicker"), 1, Map.of(WoodlandItems.DRY_REED, 12, WoodlandItems.BRANCH, 3)),
		new Recipe(WoodlandItems.BACKS.get("back_star"), 1, Map.of(WoodlandItems.STAR_SHARD, 5, WoodlandItems.DRY_REED, 4)),
		new Recipe(WoodlandItems.BELL_SCORE, 1, Map.of(WoodlandItems.DRY_REED, 1)),
		new Recipe(Furniture.of("reed_cello").asItem(), 1, Map.of(WoodlandItems.DRY_REED, 10, WoodlandItems.BRANCH, 4)),
		new Recipe(Furniture.of("music_stand").asItem(), 1, Map.of(WoodlandItems.BRANCH, 3, WoodlandItems.DRY_REED, 2)),
		new Recipe(WoodlandItems.CLOTH, 2, Map.of(WoodlandItems.DRY_REED, 1)),
		new Recipe(WoodlandItems.PAINT_BOX, 1, Map.of(WoodlandItems.BRANCH, 3, WoodlandItems.RIVER_CLAY, 2)),
		new Recipe(Furniture.of("easel").asItem(), 1, Map.of(WoodlandItems.BRANCH, 5, WoodlandItems.RIVER_CLAY, 1)),
		new Recipe(Furniture.of("driftwood_plank").asItem(), 6, Map.of(WoodlandItems.DRIFTWOOD, 1)),
		new Recipe(Furniture.of("driftwood_bench").asItem(), 1, Map.of(WoodlandItems.DRIFTWOOD, 3)),
		new Recipe(Furniture.of("sea_glass_pane").asItem(), 4, Map.of(WoodlandItems.SEA_GLASS, 2, WoodlandItems.BRANCH, 1)),
		new Recipe(Furniture.of("sea_glass_lamp").asItem(), 1, Map.of(WoodlandItems.SEA_GLASS, 3, WoodlandItems.DRIFTWOOD, 1)),
		new Recipe(Furniture.of("shell_lamp").asItem(), 1, Map.of(WoodlandItems.SEA_GLASS, 2, WoodlandItems.RIVER_CLAY, 2)),
		new Recipe(Furniture.of("bamboo_mat").asItem(), 4, Map.of(WoodlandItems.ISLE_BAMBOO, 2)),
		new Recipe(Furniture.of("bamboo_screen").asItem(), 1, Map.of(WoodlandItems.ISLE_BAMBOO, 3)),
		new Recipe(Furniture.of("isle_lantern").asItem(), 1, Map.of(WoodlandItems.PEBBLE, 5, WoodlandItems.ISLE_BAMBOO, 1)),
		new Recipe(Furniture.of("cedar_tub").asItem(), 1, Map.of(WoodlandItems.DRIFTWOOD, 2, WoodlandItems.BRANCH, 4)),
		new Recipe(Furniture.of("station_sign").asItem(), 1, Map.of(WoodlandItems.DRIFTWOOD, 2, WoodlandItems.PEBBLE, 1)),
		new Recipe(Furniture.of("log_pile").asItem(), 1, Map.of(WoodlandItems.BRANCH, 4)),
		new Recipe(Furniture.of("picnic_mat").asItem(), 2, Map.of(WoodlandItems.DRY_REED, 3)),
		new Recipe(Furniture.of("planter").asItem(), 1, Map.of(WoodlandItems.BRANCH, 2, WoodlandItems.DRY_REED, 2)),
		new Recipe(Furniture.of("snowman").asItem(), 1, Map.of(Items.SNOWBALL, 6, WoodlandItems.BRANCH, 1)),
		new Recipe(WoodlandItems.UMBRELLAS.get("umbrella_leaf"), 1, Map.of(WoodlandItems.BRANCH, 1, WoodlandItems.DRY_REED, 2)),
		new Recipe(Furniture.of("lamp_post").asItem(), 1, Map.of(WoodlandItems.BRANCH, 4, WoodlandItems.RIVER_CLAY, 2), true),
		new Recipe(Furniture.of("stone_lantern").asItem(), 1, Map.of(WoodlandItems.PEBBLE, 6, WoodlandItems.DRY_REED, 1), true),
		new Recipe(Furniture.of("birdbath").asItem(), 1, Map.of(WoodlandItems.PEBBLE, 6, WoodlandItems.RIVER_CLAY, 1), true),
		new Recipe(Furniture.of("stone_frog").asItem(), 1, Map.of(WoodlandItems.PEBBLE, 8), true),
		new Recipe(Furniture.of("scarecrow").asItem(), 1, Map.of(WoodlandItems.BRANCH, 2, WoodlandItems.DRY_REED, 5), true),
		new Recipe(Furniture.of("straw_hive").asItem(), 1, Map.of(WoodlandItems.DRY_REED, 6, WoodlandItems.BRANCH, 2), true),
		new Recipe(Furniture.of("picnic_basket").asItem(), 1, Map.of(WoodlandItems.DRY_REED, 4), true),
		new Recipe(Furniture.of("parasol").asItem(), 1, Map.of(WoodlandItems.BRANCH, 3, WoodlandItems.DRY_REED, 5), true),
		new Recipe(Furniture.of("wind_vane").asItem(), 1, Map.of(WoodlandItems.BRANCH, 4), true),
		new Recipe(Furniture.of("fish_streamer").asItem(), 1, Map.of(WoodlandItems.BRANCH, 2, WoodlandItems.DRY_REED, 4), true),
		new Recipe(Furniture.of("kite").asItem(), 1, Map.of(WoodlandItems.BRANCH, 1, WoodlandItems.DRY_REED, 3), true),
		new Recipe(Furniture.of("pumpkin_lamp").asItem(), 1, Map.of(WoodlandItems.CROPS.get("fist_pumpkin"), 3, WoodlandItems.DRY_REED, 1), true),
		new Recipe(WoodlandItems.UMBRELLAS.get("umbrella_star"), 1, Map.of(WoodlandItems.STAR_SHARD, 3, WoodlandItems.BRANCH, 1), true),
		new Recipe(WoodlandItems.EVENINGS.get("leaf_wreath"), 1, Map.of(WoodlandItems.BRANCH, 2, WoodlandItems.DRY_REED, 2)),
		new Recipe(WoodlandItems.EVENINGS.get("snow_bell"), 1, Map.of(WoodlandItems.RIVER_CLAY, 2, WoodlandItems.PEBBLE, 1)),
		new Recipe(WoodlandItems.EVENINGS.get("spark_stick"), 2, Map.of(WoodlandItems.BRANCH, 1, WoodlandItems.PEBBLE, 1)),
		new Recipe(WoodlandItems.EVENINGS.get("paper_boat_lantern"), 3, Map.of(WoodlandItems.DRY_REED, 3)),
		new Recipe(WoodlandItems.EVENINGS.get("song_sheet"), 1, Map.of(WoodlandItems.DRY_REED, 2)),
		new Recipe(Items.SPRUCE_PLANKS, 8, Map.of(WoodlandItems.BRANCH, 2)),
		new Recipe(Items.OAK_PLANKS, 8, Map.of(WoodlandItems.BRANCH, 2)),
		new Recipe(Items.SPRUCE_FENCE, 6, Map.of(WoodlandItems.BRANCH, 1)),
		new Recipe(Items.SPRUCE_STAIRS, 6, Map.of(WoodlandItems.BRANCH, 2)),
		new Recipe(Items.SPRUCE_DOOR, 1, Map.of(WoodlandItems.BRANCH, 2)),
		new Recipe(Items.COBBLESTONE, 8, Map.of(WoodlandItems.PEBBLE, 2)),
		new Recipe(Items.STONE_BRICKS, 8, Map.of(WoodlandItems.PEBBLE, 3)),
		new Recipe(Items.BRICKS, 6, Map.of(WoodlandItems.RIVER_CLAY, 3)),
		new Recipe(Items.GLASS, 4, Map.of(WoodlandItems.RIVER_CLAY, 1, WoodlandItems.PEBBLE, 1)),
		new Recipe(Items.CHEST, 1, Map.of(WoodlandItems.BRANCH, 4)));

	private static final List<Ware> ALWAYS = List.of(
		new Ware(WoodlandItems.MIST_CANDY, 1, 15), new Ware(WoodlandItems.PINE_TEA, 1, 25), new Ware(WoodlandItems.REED_TEA, 1, 25), new Ware(WoodlandItems.PLUM_TEA, 1, 25),
		new Ware(WoodlandItems.WATERING_CAN, 1, 60), seeds("fist_pumpkin"), seeds("dusk_bean"), seeds("honeyroot"), seeds("mist_rice"),
		new Ware(Items.LANTERN, 1, 20), new Ware(Items.DIRT, 16, 10));
	private static final List<Ware> NOW_AND_THEN = List.of(
		flower(Hue.WHITE, "chimebell"), flower(Hue.RED, "chimebell"), flower(Hue.YELLOW, "chimebell"),
		flower(Hue.WHITE, "wickflower"), flower(Hue.RED, "wickflower"), flower(Hue.YELLOW, "wickflower"),
		flower(Hue.WHITE, "mistthistle"), flower(Hue.RED, "mistthistle"), flower(Hue.YELLOW, "mistthistle"),
		new Ware(WoodlandItems.MIST_TEA, 1, 60), new Ware(Items.WHITE_TULIP, 4, 18), new Ware(Items.PINK_TULIP, 4, 18), new Ware(Items.CORNFLOWER, 4, 18),
		new Ware(Items.LILY_OF_THE_VALLEY, 4, 24), new Ware(Items.ROSE_BUSH, 2, 24), new Ware(Items.PEONY, 2, 24), new Ware(Items.CHERRY_SAPLING, 1, 60),
		new Ware(Items.BIRCH_SAPLING, 1, 30), new Ware(Items.AZALEA, 2, 30), new Ware(Items.MOSS_BLOCK, 8, 24), new Ware(Items.FLOWER_POT, 2, 16),
		new Ware(Items.PAINTING, 1, 45), new Ware(Items.BOOKSHELF, 2, 40), new Ware(Items.CANDLE, 4, 24), new Ware(Items.CAMPFIRE, 1, 40),
		new Ware(WoodlandItems.BACKS.get("back_roll"), 1, 90, 0), new Ware(WoodlandItems.BACKS.get("back_leaf"), 1, 120, 1), new Ware(WoodlandItems.BACKS.get("back_shell"), 1, 160, 2),
		new Ware(WoodlandItems.BACKS.get("back_wings"), 1, 260, 3), new Ware(Furniture.of("hum_seed").asItem(), 1, 70, 1),
		new Ware(Furniture.of("cloth_table").asItem(), 1, 90, 0), new Ware(Furniture.of("brass_clock").asItem(), 1, 120, 0),
		new Ware(WoodlandItems.UMBRELLAS.get("umbrella_indigo"), 1, 90, 0), new Ware(WoodlandItems.UMBRELLAS.get("umbrella_rust"), 1, 110, 1),
		new Ware(WoodlandItems.UMBRELLAS.get("umbrella_petal"), 1, 140, 2), new Ware(Furniture.of("fish_bowl").asItem(), 1, 110, 1), new Ware(Furniture.of("tea_cabinet").asItem(), 1, 140, 1),
		new Ware(Furniture.of("rust_armchair").asItem(), 1, 180, 1), new Ware(Furniture.of("display_table").asItem(), 1, 80, 1), new Ware(Furniture.of("wardrobe").asItem(), 1, 200, 2),
		new Ware(Furniture.of("music_box").asItem(), 1, 260, 2), new Ware(Furniture.of("glass_case").asItem(), 1, 120, 2), new Ware(Furniture.of("curio_cabinet").asItem(), 1, 240, 3),
		new Ware(Furniture.of("shell_gramophone").asItem(), 1, 320, 1), new Ware(Furniture.of("harmonium").asItem(), 1, 300, 2), new Ware(Furniture.of("tall_bookcase").asItem(), 1, 180, 1),
		new Ware(Furniture.of("valley_globe").asItem(), 1, 140, 1), new Ware(Furniture.of("wash_stand").asItem(), 1, 120, 0), new Ware(Furniture.of("spice_shelf").asItem(), 1, 70, 0),
		new Ware(Items.CHISELED_BOOKSHELF, 1, 40, 1), new Ware(Items.SCAFFOLDING, 4, 20, 1), new Ware(Items.ITEM_FRAME, 1, 30, 1), new Ware(Items.DECORATED_POT, 1, 45, 1),
		new Ware(Items.SUNFLOWER, 2, 24, 1), new Ware(Items.LILAC, 2, 24, 1), new Ware(Items.GLOW_LICHEN, 6, 24, 1),
		new Ware(Items.JUKEBOX, 1, 160, 2), new Ware(Items.MUSIC_DISC_CAT, 1, 220, 2), new Ware(Items.LECTERN, 1, 60, 2), new Ware(Items.LOOM, 1, 60, 2), new Ware(Items.SEA_LANTERN, 2, 60, 2),
		new Ware(Items.AMETHYST_CLUSTER, 1, 90, 3), new Ware(Items.ARMOR_STAND, 1, 60, 3), new Ware(Items.SPYGLASS, 1, 180, 3), new Ware(Items.CLOCK, 1, 120, 3));
	/** Things of the day, by the shop's size. */
	private static final int[] NEW_A_DAY = {3, 5, 7, 10};

	private Goods() {
	}

	private static Ware seeds(final String crop) {
		return new Ware(Plants.vegetable(crop).asItem(), 2, 12);
	}

	private static Ware flower(final Hue hue, final String kind) {
		return new Ware(Plants.flower(hue, kind).asItem(), 2, 14);
	}

	/** How many times its price the shopkeeper pays for the thing wanted. */
	public static final int WANTED = 3;

	/** What the shopkeeper would like above all; it stays so until somebody brings one. */
	public static @Nullable Item wanted(final Ledger valley) {
		int wanted = valley.count("wanted");
		return wanted == 0 ? null : List.copyOf(WoodlandItems.SPECIES.values()).get(wanted - 1);
	}

	/** Thinks of something that can be had at this time of year, if there is nothing wanted and there has not been today. */
	static void want(final ServerLevel level) {
		Ledger valley = Valley.of(level);
		if (valley.count("wanted") > 0 || valley.count("wantedday") == Almanac.day(level) + 1) {
			return;
		}
		List<Integer> could = new ArrayList<>();
		int index = 0;
		for (Species species : Species.all()) {
			index++;
			if (species.zone() != null && valley.has("name/" + species.id()) && species.inSeason(Almanac.season(level))) {
				could.add(index);
			}
		}
		if (!could.isEmpty()) {
			int wanted = could.get(level.getRandom().nextInt(could.size()));
			Valley.change(level.getServer(), l -> l.with("wanted", wanted));
		}
	}

	/** What the shop pays for something; nothing for what it has no use for. */
	public static int price(final Item item) {
		if (item instanceof SpeciesItem species) {
			return species.species().price();
		}
		if (item instanceof BlockItem block && block.getBlock() instanceof FlowerBlock flower) {
			return flower.hue().price;
		}
		if (WoodlandItems.DISHES.containsValue(item)) {
			return item == WoodlandItems.DISHES.get("picnic_box") ? 36 : 11;
		}
		if (item == WoodlandItems.SHARD) {
			return 6;
		}
		if (item == WoodlandItems.SEA_GLASS || item == WoodlandItems.DRIFTWOOD || item == WoodlandItems.ISLE_BAMBOO) {
			return 8;
		}
		return WoodlandItems.MATERIALS.contains(item) ? 4 : WoodlandItems.CROPS.containsValue(item) ? 3 : item == WoodlandItems.STAR_SHARD ? 15 : 0;
	}

	/**
	 * What somebody can buy today: the usual, the things of the day, and everything they have seen here before. Nothing
	 * is missed by not coming.
	 */
	public static List<Ware> today(final Ledger person, final int day, final int stage) {
		List<Ware> wares = new ArrayList<>(ALWAYS);
		Random dice = new Random(day * 7919L);
		List<Ware> fresh = new ArrayList<>();
		List<Ware> could = NOW_AND_THEN.stream().filter(w -> w.stage <= stage).toList();
		while (fresh.size() < NEW_A_DAY[Math.clamp(stage, 0, NEW_A_DAY.length - 1)]) {
			Ware ware = could.get(dice.nextInt(could.size()));
			if (!fresh.contains(ware)) {
				fresh.add(ware);
			}
		}
		for (Ware ware : NOW_AND_THEN) {
			if (fresh.contains(ware) || person.has("seen/" + id(ware.item))) {
				wares.add(ware);
			}
		}
		return wares;
	}

	/** A piece of furniture as a thank-you: something anybody could make. */
	static Item present(final RandomSource random) {
		List<Recipe> home = RECIPES.stream().filter(r -> id(r.result).startsWith("woodland:") && !r.ofStars()).toList();
		return home.get(random.nextInt(home.size())).result;
	}

	/** Something that can be made but that somebody does not know how to yet; nothing when they know it all. */
	public static @Nullable Recipe unknown(final Ledger person, final RandomSource random) {
		List<Recipe> left = Stream.concat(RECIPES.stream(), Kitchen.DISHES.stream()).filter(r -> !r.known(person) && !r.ofStars()).toList();
		return left.isEmpty() ? null : left.get(random.nextInt(left.size()));
	}

	public static String id(final Item item) {
		return BuiltInRegistries.ITEM.getKey(item).toString();
	}

	/** The item of that id; air for an id that is none, as ids also come in from clients. */
	public static Item item(final String id) {
		Identifier parsed = Identifier.tryParse(id);
		return parsed == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(parsed);
	}
}
