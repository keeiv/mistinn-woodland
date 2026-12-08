package life.shizune.woodland.registry;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import life.shizune.woodland.home.PaperedBlock;
import life.shizune.woodland.world.House;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Wallpapers for the cottage, each on everything its walls can be made of. */
public final class Wallpapers {
	/** The papers, in the order they can be chosen; before them comes none at all. */
	public static final List<String> ALL = List.of("fern", "rain", "moth", "bark", "star", "stripe", "berry", "plank");
	private static final Map<Block, List<PaperedBlock>> WALLS = new LinkedHashMap<>();

	private Wallpapers() {
	}

	static void init() {
		for (Block wall : House.papered()) {
			List<PaperedBlock> papers = new ArrayList<>();
			for (String paper : ALL) {
				String id = "papered_" + paper + "_" + BuiltInRegistries.BLOCK.getKey(wall).getPath();
				papers.add((PaperedBlock) WoodlandBlocks.register(id, PaperedBlock::new,
					BlockBehaviour.Properties.of().strength(0.8F).sound(wall.defaultBlockState().getSoundType()).noLootTable().overrideDescription("block.woodland.papered")));
			}
			WALLS.put(wall, papers);
		}
	}

	/** A wall with the paper of that number on some of its sides; the bare wall for none. */
	public static BlockState on(final Block wall, final int paper, final Collection<Direction> sides) {
		return paper == 0 || sides.isEmpty() || !WALLS.containsKey(wall) ? wall.defaultBlockState() : WALLS.get(wall).get(paper - 1).with(sides);
	}
}
