package life.shizune.woodland.registry;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.draw.ClothItem;
import life.shizune.woodland.garden.WateringCanItem;
import life.shizune.woodland.guest.Evening;
import life.shizune.woodland.item.BottleItem;
import life.shizune.woodland.item.EveningItem;
import life.shizune.woodland.item.FluteItem;
import life.shizune.woodland.item.PresentItem;
import life.shizune.woodland.item.RaftTallyItem;
import life.shizune.woodland.item.ReedRodItem;
import life.shizune.woodland.item.SpeciesItem;
import life.shizune.woodland.nature.Species;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;

/** The mod's items, and the creative tab that lists them. */
public final class WoodlandItems {
	/** 鐘心: what hangs in a bell and gives it a voice. The traveller finds it in their own pocket. */
	public static final Item BELL_HEART = register("bell_heart", Item::new, new Item.Properties().stacksTo(1));
	/** 蘆竿: the heron's spare rod, lent for good. */
	public static final Item REED_ROD = register("reed_rod", ReedRodItem::new, new Item.Properties().stacksTo(1));

	public static final Item BRANCH = register("branch", Item::new, new Item.Properties());
	public static final Item PEBBLE = register("pebble", Item::new, new Item.Properties());
	public static final Item DRY_REED = register("dry_reed", Item::new, new Item.Properties());
	public static final Item RIVER_CLAY = register("river_clay", Item::new, new Item.Properties());
	/** What lies about every day for the taking. */
	public static final List<Item> MATERIALS = List.of(BRANCH, PEBBLE, DRY_REED, RIVER_CLAY);

	/** 素布: to draw on. */
	public static final Item CLOTH = register("cloth", Item::new, new Item.Properties());
	/** 顏料盒: keeps the colours of flowers. */
	public static final Item PAINT_BOX = register("paint_box", Item::new, about(new Item.Properties().stacksTo(1), "paint_box"));
	/** A piece of something old. */
	public static final Item SHARD = register("shard", Item::new, new Item.Properties());
	/** Only ever lies on the ground: a patch with something in it. */
	public static final Item LOOSE_EARTH = register("loose_earth", Item::new, new Item.Properties());
	/** Paper for the bell's own tune. */
	public static final Item BELL_SCORE = register("bell_score", Item::new, new Item.Properties().stacksTo(1));
	/** What lies about on the isles. */
	public static final Item SEA_GLASS = register("sea_glass", Item::new, new Item.Properties());
	public static final Item DRIFTWOOD = register("driftwood", Item::new, new Item.Properties());
	public static final Item ISLE_BAMBOO = register("isle_bamboo", Item::new, new Item.Properties());
	/** 筏牌: the picture on the way to somewhere new. */
	public static final Item RAFT_TOKEN = register("raft_token", RaftTallyItem::new, about(new Item.Properties().stacksTo(1), "raft_token"));

	public static final Item PINE_TEA = register("pine_tea", Item::new, new Item.Properties());
	public static final Item PLUM_TEA = register("plum_tea", Item::new, new Item.Properties());
	public static final Item REED_TEA = register("reed_tea", Item::new, new Item.Properties());
	public static final Item MIST_TEA = register("mist_tea", Item::new, new Item.Properties());
	/** The teas that can be carried to the fire. */
	public static final List<Item> TEAS = List.of(PINE_TEA, PLUM_TEA, REED_TEA, MIST_TEA);

	/** 漂流瓶: a bottle with a paper in it. */
	public static final Item DRIFT_BOTTLE = register("drift_bottle", BottleItem::new, about(new Item.Properties(), "drift_bottle"));

	/** Things people drop about the valley and would like back. */
	public static final List<Item> LOST = List.of(register("lost_mitten", Item::new, new Item.Properties()), register("lost_key", Item::new, new Item.Properties()),
		register("lost_whistle", Item::new, new Item.Properties()));
	/** 包裹: on its way to somebody. */
	public static final Item PARCEL = register("parcel", Item::new, new Item.Properties());

	/** What the bell is rung with for an evening of its own, by their ids. */
	public static final Map<String, Item> EVENINGS = evenings();
	/** 照片: from one of those evenings. */
	public static final Item PHOTOGRAPH = register("photograph", Item::new, new Item.Properties().stacksTo(1));

	/** 禮物: wrapped, with something in it. */
	public static final Item PRESENT = register("present", PresentItem::new, new Item.Properties());
	/** 霧糖: what a mistling cannot say no to. */
	public static final Item MIST_CANDY = register("mist_candy", Item::new, about(new Item.Properties(), "mist_candy"));
	/** 蘆笛. */
	public static final Item FLUTE = register("flute", FluteItem::new, about(new Item.Properties().stacksTo(1), "flute"));
	/** Small things to be proud of, by their ids. */
	public static final Map<String, Item> MEDALS = each(List.of("medal_drum", "medal_tea"), id -> about(new Item.Properties().stacksTo(1), id));
	/** 澆水壺. */
	public static final Item WATERING_CAN = register("watering_can", WateringCanItem::new, about(new Item.Properties().stacksTo(1), "watering_can"));
	/** 星屑: falls on clear nights. */
	public static final Item STAR_SHARD = register("star_shard", Item::new, new Item.Properties());
	/** What the garden bears, by its id. */
	public static final Map<String, Item> CROPS = each(Plants.CROPS, id -> new Item.Properties());
	/** What can be cooked, by its id. */
	public static final Map<String, Item> DISHES = each(Dishes.ALL, id -> about(Dishes.food(id), id));

	/** Things for the head, by their ids. */
	public static final Map<String, Item> HATS = each(List.of("straw_hat", "lily_hat", "knitted_cap", "flower_crown", "acorn_cap", "mushroom_hat", "ticket_cap", "night_cap"),
		id -> new Item.Properties().stacksTo(1).equippable(EquipmentSlot.HEAD));

	/** Things for the back, by their ids. */
	public static final Map<String, Item> BACKS = each(List.of("back_wicker", "back_roll", "back_leaf", "back_shell", "back_wings", "back_star"),
		id -> new Item.Properties().stacksTo(1).equippable(EquipmentSlot.CHEST));

	/** Umbrellas, by their ids. */
	public static final Map<String, Item> UMBRELLAS = each(List.of("umbrella_leaf", "umbrella_indigo", "umbrella_rust", "umbrella_petal", "umbrella_star"),
		id -> about(new Item.Properties().stacksTo(1), "umbrella"));

	/** Everything that has a word of its own, by its id. */
	public static final Map<String, Item> SPECIES = species();

	private WoodlandItems() {
	}

	/** Registers the blocks' items and the creative tab. */
	public static void init() {
		block(WoodlandBlocks.VERDIGRIS_BELL);
		block(WoodlandBlocks.NAME_DESK);
		block(WoodlandBlocks.WORKBENCH);
		block(WoodlandBlocks.BOUNDARY_STONE);
		block(WoodlandBlocks.MAILBOX);
		block(WoodlandBlocks.LANDING_BELL);
		register("drawn_cloth", p -> new ClothItem(WoodlandBlocks.DRAWN_CLOTH, p), new Item.Properties().useBlockDescriptionPrefix());
		Furniture.all().forEach(WoodlandItems::block);
		Plants.flowers().forEach(WoodlandItems::block);
		for (String crop : Plants.CROPS) {
			register(crop + "_seeds", p -> new BlockItem(Plants.vegetable(crop), p), new Item.Properties());
		}
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Woodland.id("main"), FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.woodland"))
			.icon(() -> new ItemStack(WoodlandBlocks.VERDIGRIS_BELL))
			.displayItems(WoodlandItems::list)
			.build());
	}

	private static void list(final CreativeModeTab.ItemDisplayParameters parameters, final CreativeModeTab.Output output) {
		output.accept(REED_ROD);
		output.accept(WoodlandBlocks.WORKBENCH);
		Furniture.all().forEach(output::accept);
		HATS.values().forEach(output::accept);
		UMBRELLAS.values().forEach(output::accept);
		BACKS.values().forEach(output::accept);
		output.accept(FLUTE);
		output.accept(MIST_CANDY);
		output.accept(PRESENT);
		MEDALS.values().forEach(output::accept);
		output.accept(WATERING_CAN);
		Plants.flowers().forEach(output::accept);
		for (String crop : Plants.CROPS) {
			output.accept(Plants.vegetable(crop));
			output.accept(CROPS.get(crop));
		}
		DISHES.values().forEach(output::accept);
		MATERIALS.forEach(output::accept);
		output.accept(CLOTH);
		output.accept(SHARD);
		output.accept(BELL_SCORE);
		output.accept(SEA_GLASS);
		output.accept(DRIFTWOOD);
		output.accept(ISLE_BAMBOO);
		output.accept(STAR_SHARD);
		EVENINGS.values().forEach(output::accept);
		TEAS.forEach(output::accept);
		output.accept(DRIFT_BOTTLE);
	}

	/** Gives an item a line under its name. */
	private static Item.Properties about(final Item.Properties properties, final String id) {
		return properties.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.woodland." + id + ".about"))));
	}

	private static Map<String, Item> each(final List<String> ids, final Function<String, Item.Properties> properties) {
		Map<String, Item> all = new LinkedHashMap<>();
		for (String id : ids) {
			all.put(id, register(id, Item::new, properties.apply(id)));
		}
		return Collections.unmodifiableMap(all);
	}

	private static Map<String, Item> evenings() {
		Map<String, Item> all = new LinkedHashMap<>();
		for (Evening evening : Evening.values()) {
			all.put(evening.item, register(evening.item, p -> new EveningItem(p, evening), about(new Item.Properties(), evening.item)));
		}
		return Collections.unmodifiableMap(all);
	}

	private static Map<String, Item> species() {
		Map<String, Item> all = new LinkedHashMap<>();
		for (Species species : Species.all()) {
			all.put(species.id(), register(species.id(), p -> new SpeciesItem(species, p), new Item.Properties()));
		}
		return Collections.unmodifiableMap(all);
	}

	private static void block(final Block block) {
		register(BuiltInRegistries.BLOCK.getKey(block).getPath(), p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
	}

	private static Item register(final String name, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Woodland.id(name));
		Item item = factory.apply(properties.setId(key));
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}
