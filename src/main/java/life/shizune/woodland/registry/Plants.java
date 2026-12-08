package life.shizune.woodland.registry;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import life.shizune.woodland.garden.BurrLeavesBlock;
import life.shizune.woodland.garden.FlowerBlock;
import life.shizune.woodland.garden.Hue;
import life.shizune.woodland.garden.SproutBlock;
import life.shizune.woodland.garden.VegetableBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** What grows in people's gardens: three flowers in eight colours each, four things to eat, and the chestnut tree. */
public final class Plants {
	public static final List<String> KINDS = List.of("chimebell", "wickflower", "mistthistle");
	public static final List<String> CROPS = List.of("fist_pumpkin", "dusk_bean", "honeyroot", "mist_rice");

	private static final Map<String, Block> FLOWERS = new LinkedHashMap<>();
	private static final Map<String, Block> VEGETABLES = new LinkedHashMap<>();

	static {
		for (String kind : KINDS) {
			for (Hue hue : Hue.values()) {
				String id = hue.id() + "_" + kind;
				FLOWERS.put(id, WoodlandBlocks.register(id, p -> new FlowerBlock(p, kind, hue), plant()));
			}
		}
		for (String crop : CROPS) {
			VEGETABLES.put(crop, WoodlandBlocks.register(crop + "_plant", p -> new VegetableBlock(p, crop), plant()));
		}
	}

	public static final Block BURR_LEAVES = WoodlandBlocks.register("burr_leaves", BurrLeavesBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2F).sound(SoundType.GRASS).noOcclusion().randomTicks());
	public static final Block CHESTNUT_SPROUT = WoodlandBlocks.register("chestnut_sprout", SproutBlock::new, plant());

	private Plants() {
	}

	/** Loads the class. */
	public static void init() {
	}

	private static BlockBehaviour.Properties plant() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.POPPED).randomTicks();
	}

	public static Block flower(final Hue hue, final String kind) {
		return FLOWERS.get(hue.id() + "_" + kind);
	}

	public static Collection<Block> flowers() {
		return FLOWERS.values();
	}

	/** The plant a crop grows on; its item is the seeds. */
	public static Block vegetable(final String crop) {
		return VEGETABLES.get(crop);
	}
}
