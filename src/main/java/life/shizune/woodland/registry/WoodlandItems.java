package life.shizune.woodland.registry;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.item.BottleItem;
import life.shizune.woodland.item.ReedRodItem;
import life.shizune.woodland.item.SpeciesItem;
import life.shizune.woodland.nature.Species;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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

	public static final Item PINE_TEA = register("pine_tea", Item::new, new Item.Properties());
	public static final Item PLUM_TEA = register("plum_tea", Item::new, new Item.Properties());
	public static final Item REED_TEA = register("reed_tea", Item::new, new Item.Properties());
	public static final Item MIST_TEA = register("mist_tea", Item::new, new Item.Properties());
	/** The teas that can be carried to the fire. */
	public static final List<Item> TEAS = List.of(PINE_TEA, PLUM_TEA, REED_TEA, MIST_TEA);

	/** 漂流瓶: a bottle with a paper in it. */
	public static final Item DRIFT_BOTTLE = register("drift_bottle", BottleItem::new, new Item.Properties());

	/** The fifty-six, by their ids. */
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
		Furniture.all().forEach(WoodlandItems::block);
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
		MATERIALS.forEach(output::accept);
		TEAS.forEach(output::accept);
		output.accept(DRIFT_BOTTLE);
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
