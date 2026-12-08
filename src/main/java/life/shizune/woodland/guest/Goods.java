package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import life.shizune.woodland.registry.WoodlandBlocks;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** What can be made at the bench, and what the stall sells. */
public final class Goods {
	/** Something made at the bench: what comes of it, how many, and what goes into it. */
	public record Recipe(Item result, int many, Map<Item, Integer> needs) {
	}

	/** Something in the shop, from the size of shop it needs (see {@link life.shizune.woodland.world.Store}). */
	public record Ware(Item item, int many, int price, int stage) {
		private Ware(final Item item, final int many, final int price) {
			this(item, many, price, 0);
		}
	}

	public static final List<Recipe> RECIPES = List.of(
		new Recipe(WoodlandBlocks.STUMP_TABLE.asItem(), 1, Map.of(WoodlandItems.BRANCH, 4)),
		new Recipe(WoodlandBlocks.BARK_STOOL.asItem(), 1, Map.of(WoodlandItems.BRANCH, 2)),
		new Recipe(WoodlandBlocks.MOSS_LANTERN.asItem(), 1, Map.of(WoodlandItems.RIVER_CLAY, 1, WoodlandItems.DRY_REED, 1)),
		new Recipe(WoodlandBlocks.REED_MAT.asItem(), 2, Map.of(WoodlandItems.DRY_REED, 2)),
		new Recipe(WoodlandBlocks.CLAY_VASE.asItem(), 1, Map.of(WoodlandItems.RIVER_CLAY, 2)),
		new Recipe(WoodlandBlocks.BOOK_PILE.asItem(), 1, Map.of(WoodlandItems.DRY_REED, 3)),
		new Recipe(WoodlandBlocks.WIND_CHIME.asItem(), 1, Map.of(WoodlandItems.PEBBLE, 2, WoodlandItems.DRY_REED, 1)),
		new Recipe(WoodlandBlocks.LEAF_SCREEN.asItem(), 1, Map.of(WoodlandItems.BRANCH, 2, WoodlandItems.DRY_REED, 2)),
		new Recipe(WoodlandBlocks.TEA_STOVE.asItem(), 1, Map.of(WoodlandItems.RIVER_CLAY, 4, WoodlandItems.PEBBLE, 4)),
		new Recipe(WoodlandBlocks.FOUND_SHELF.asItem(), 1, Map.of(WoodlandItems.BRANCH, 5)),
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
		new Ware(WoodlandItems.PINE_TEA, 1, 25), new Ware(WoodlandItems.REED_TEA, 1, 25), new Ware(WoodlandItems.PLUM_TEA, 1, 25),
		new Ware(Items.LANTERN, 1, 20), new Ware(Items.DIRT, 16, 10));
	private static final List<Ware> NOW_AND_THEN = List.of(
		new Ware(WoodlandItems.MIST_TEA, 1, 60), new Ware(Items.WHITE_TULIP, 4, 18), new Ware(Items.PINK_TULIP, 4, 18), new Ware(Items.CORNFLOWER, 4, 18),
		new Ware(Items.LILY_OF_THE_VALLEY, 4, 24), new Ware(Items.ROSE_BUSH, 2, 24), new Ware(Items.PEONY, 2, 24), new Ware(Items.CHERRY_SAPLING, 1, 60),
		new Ware(Items.BIRCH_SAPLING, 1, 30), new Ware(Items.AZALEA, 2, 30), new Ware(Items.MOSS_BLOCK, 8, 24), new Ware(Items.FLOWER_POT, 2, 16),
		new Ware(Items.PAINTING, 1, 45), new Ware(Items.BOOKSHELF, 2, 40), new Ware(Items.CANDLE, 4, 24), new Ware(Items.CAMPFIRE, 1, 40),
		new Ware(Items.CHISELED_BOOKSHELF, 1, 40, 1), new Ware(Items.SCAFFOLDING, 4, 20, 1), new Ware(Items.ITEM_FRAME, 1, 30, 1), new Ware(Items.DECORATED_POT, 1, 45, 1),
		new Ware(Items.SUNFLOWER, 2, 24, 1), new Ware(Items.LILAC, 2, 24, 1), new Ware(Items.GLOW_LICHEN, 6, 24, 1),
		new Ware(Items.JUKEBOX, 1, 160, 2), new Ware(Items.MUSIC_DISC_CAT, 1, 220, 2), new Ware(Items.LECTERN, 1, 60, 2), new Ware(Items.LOOM, 1, 60, 2), new Ware(Items.SEA_LANTERN, 2, 60, 2),
		new Ware(Items.AMETHYST_CLUSTER, 1, 90, 3), new Ware(Items.ARMOR_STAND, 1, 60, 3), new Ware(Items.SPYGLASS, 1, 180, 3), new Ware(Items.CLOCK, 1, 120, 3));
	/** Things of the day, by the shop's size. */
	private static final int[] NEW_A_DAY = {3, 5, 7, 10};

	private Goods() {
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

	public static String id(final Item item) {
		return BuiltInRegistries.ITEM.getKey(item).toString();
	}

	/** The item of that id; air for an id that is none, as ids also come in from clients. */
	public static Item item(final String id) {
		Identifier parsed = Identifier.tryParse(id);
		return parsed == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(parsed);
	}
}
