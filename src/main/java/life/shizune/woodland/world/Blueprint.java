package life.shizune.woodland.world;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Something built by hand, kept as the blocks it is made of. What was always in the valley is written chunk by chunk as
 * the land is made; what the guests build later is placed in the living world ({@link #build}).
 */
public final class Blueprint {
	/** Everything that stands in the valley from the first day. */
	public static final Blueprint VALLEY = Places.valley();

	private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
	private Map<Long, Map<BlockPos, BlockState>> byChunk = Map.of();

	/** One block. */
	Blueprint set(final int x, final int y, final int z, final BlockState state) {
		BlockPos pos = new BlockPos(x, y, z);
		// a later block takes the earlier one's place in the order too, so doors and lamps come after their walls
		this.blocks.remove(pos);
		this.blocks.put(pos, state);
		return this;
	}

	Blueprint set(final int x, final int y, final int z, final Block block) {
		return this.set(x, y, z, block.defaultBlockState());
	}

	/** A solid box, both corners included. */
	Blueprint box(final int x0, final int y0, final int z0, final int x1, final int y1, final int z1, final Block block) {
		for (int y = y0; y <= y1; y++) {
			for (int x = x0; x <= x1; x++) {
				for (int z = z0; z <= z1; z++) {
					this.set(x, y, z, block);
				}
			}
		}
		return this;
	}

	/** Level ground for a building: air above, earth below down to the land, the floor itself left to the caller. */
	Blueprint plot(final int x0, final int z0, final int x1, final int z1, final int floor, final int height) {
		this.box(x0, floor + 1, z0, x1, floor + height, z1, Blocks.AIR);
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				for (int y = Math.min(floor, ValleyShape.ground(x, z)); y < floor; y++) {
					this.set(x, y, z, Blocks.DIRT);
				}
				this.set(x, floor, z, Blocks.GRASS_BLOCK);
			}
		}
		return this;
	}

	Blueprint done() {
		Map<Long, Map<BlockPos, BlockState>> sorted = new HashMap<>();
		this.blocks.forEach((pos, state) -> sorted.computeIfAbsent(
			ChunkPos.pack(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ())), k -> new LinkedHashMap<>()).put(pos, state));
		this.byChunk = sorted;
		return this;
	}

	/** The blocks this is made of. */
	public Map<BlockPos, BlockState> blocks() {
		return this.blocks;
	}

	/** Writes the part that lies in one chunk while the land is being made. */
	void write(final WorldGenLevel level, final ChunkPos chunk) {
		Map<BlockPos, BlockState> part = this.byChunk.get(chunk.pack());
		if (part == null) {
			return;
		}
		part.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
		part.keySet().forEach(pos -> {
			join(level, pos);
			// what stands just over the edge of the chunk was put there before this was
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos beside = pos.relative(side);
				BlockState other = part.containsKey(beside) ? null : this.blocks.get(beside);
				if (other != null && !other.isAir() && level.getBlockState(beside).is(other.getBlock())) {
					join(level, beside);
				}
			}
		});
	}

	private static void join(final WorldGenLevel level, final BlockPos pos) {
		BlockState placed = level.getBlockState(pos);
		BlockState joined = Block.updateFromNeighbourShapes(placed, level, pos);
		if (joined != placed && !joined.isAir()) {
			level.setBlock(pos, joined, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	/** Puts the whole of it into the living world, round whatever somebody has set down there. */
	public void build(final ServerLevel level) {
		List<BlockPos> free = this.blocks.keySet().stream().filter(pos -> !Keepsafe.placed(level, pos)).toList();
		free.forEach(pos -> level.setBlock(pos, this.blocks.get(pos), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
		free.forEach(pos -> {
			BlockState placed = level.getBlockState(pos);
			level.setBlock(pos, Block.updateFromNeighbourShapes(placed, level, pos), Block.UPDATE_ALL);
		});
	}
}
