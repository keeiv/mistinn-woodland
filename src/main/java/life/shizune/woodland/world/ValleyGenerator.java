package life.shizune.woodland.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.jspecify.annotations.Nullable;

/**
 * Makes the valley: {@link ValleyShape}'s ground and water, the trees and flowers of each part's biome, and last the
 * few things people have built there ({@link Blueprint}). No caves, no ores, no structures.
 */
public final class ValleyGenerator extends ChunkGenerator {
	public static final MapCodec<ValleyGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)
	).apply(i, i.stable(ValleyGenerator::new)));
	private static final int BOTTOM = 0;
	private static final int DEPTH = 256;
	/** Above this the mountain begins. */
	private static final int SLOPES = ValleyShape.GROUND + 5;

	public ValleyGenerator(final BiomeSource biomes) {
		super(biomes);
	}

	@Override
	protected MapCodec<? extends ChunkGenerator> codec() {
		return CODEC;
	}

	@Override
	public ChunkGeneratorStructureState createState(final HolderLookup<StructureSet> sets, final RandomState random, final long seed) {
		return ChunkGeneratorStructureState.createForFlat(random, seed, this.getOrigin(random), this.biomeSource, java.util.stream.Stream.empty());
	}

	@Override
	public CompletableFuture<ChunkAccess> buildTerrain(
		final ChunkAccess chunk, final Blender blender, final RandomState random, final StructureManager structures,
		final BiomeManager biomes, final @Nullable WorldGenRegion carverRegion, final Set<Holder<Biome>> possibleBiomes
	) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		Heightmap floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
		Heightmap top = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
		for (int x = 0; x < 16; x++) {
			for (int z = 0; z < 16; z++) {
				int wx = chunk.getPos().getMinBlockX() + x;
				int wz = chunk.getPos().getMinBlockZ() + z;
				int ground = ValleyShape.ground(wx, wz);
				int surface = ValleyShape.surface(wx, wz);
				for (int y = BOTTOM; y <= surface; y++) {
					BlockState state = block(wx, y, wz, ground, surface);
					chunk.setBlockState(pos.set(wx, y, wz), state);
					floor.update(x, y, z, state);
					top.update(x, y, z, state);
				}
			}
		}
		return CompletableFuture.completedFuture(chunk);
	}

	private static BlockState block(final int x, final int y, final int z, final int ground, final int surface) {
		if (y == BOTTOM) {
			return Blocks.BEDROCK.defaultBlockState();
		}
		if (y > ground) {
			// eight is water on its way down, one is water just over the edge
			int level = y <= ValleyShape.WATER || !ValleyShape.falls(x, z) ? 0 : y == ValleyShape.UPPER_WATER ? 1 : 8;
			return Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, level);
		}
		boolean wet = surface > ground;
		if (y < ground - 3) {
			return ground > ValleyShape.WATER + 5 ? rock(x, y, z) : Blocks.STONE.defaultBlockState();
		}
		if (wet && z <= ValleyShape.FALL_Z && z > ValleyShape.FALL_Z - 3) {
			return rock(x, y, z);
		}
		if (wet) {
			double grain = ValleyShape.noise(x * 0.21 + 11.0, z * 0.21);
			return (grain > 0.35 ? Blocks.CLAY : grain > -0.2 ? Blocks.GRAVEL : Blocks.SAND).defaultBlockState();
		}
		if (y < ground && drop(x, z, ground) > 1) {
			return rock(x, y, z);
		}
		// up the mountain every step would show a side of bare earth: moss and rock instead
		// lower down moss only breaks up the line of earth along the banks
		if (y == ground && drop(x, z, ground) > 0) {
			double green = ValleyShape.noise(x * 0.13, z * 0.13 + 40.0);
			if (ground <= SLOPES) {
				return (green > 0.0 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK).defaultBlockState();
			}
			return green > -0.3 ? Blocks.MOSS_BLOCK.defaultBlockState() : rock(x, y, z);
		}
		return (y == ground ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState();
	}

	/** How far the land drops away beside this column: past one block, what is under the grass shows. */
	private static int drop(final int x, final int z, final int ground) {
		int least = Math.min(Math.min(ValleyShape.ground(x - 1, z), ValleyShape.ground(x + 1, z)), Math.min(ValleyShape.ground(x, z - 1), ValleyShape.ground(x, z + 1)));
		return ground - least;
	}

	/** The mountain's rock: banded, and green where the fog keeps it wet. */
	private static BlockState rock(final int x, final int y, final int z) {
		double damp = ValleyShape.noise(x * 0.17 + y * 0.31, z * 0.17 - y * 0.23);
		double band = ValleyShape.noise(x * 0.04 + 31.0, y * 0.4 + z * 0.04);
		if (damp > 0.38) {
			return Blocks.MOSS_BLOCK.defaultBlockState();
		}
		return (damp > 0.12 ? Blocks.MOSSY_COBBLESTONE : band > 0.3 ? Blocks.ANDESITE : band < -0.45 ? Blocks.TUFF : Blocks.STONE).defaultBlockState();
	}

	@Override
	public void applyBiomeDecoration(final WorldGenLevel level, final ChunkAccess chunk, final StructureManager structures) {
		super.applyBiomeDecoration(level, chunk, structures);
		Blueprint.VALLEY.write(level, chunk.getPos());
	}

	@Override
	public int getBaseHeight(final int x, final int z, final Heightmap.Types type, final LevelHeightAccessor heights, final RandomState random) {
		return (type == Heightmap.Types.OCEAN_FLOOR_WG || type == Heightmap.Types.OCEAN_FLOOR ? ValleyShape.ground(x, z) : ValleyShape.surface(x, z)) + 1;
	}

	@Override
	public NoiseColumn getBaseColumn(final int x, final int z, final LevelHeightAccessor heights, final RandomState random) {
		int ground = ValleyShape.ground(x, z);
		int surface = ValleyShape.surface(x, z);
		BlockState[] column = new BlockState[surface + 1 - BOTTOM];
		for (int y = BOTTOM; y <= surface; y++) {
			column[y - BOTTOM] = block(x, y, z, ground, surface);
		}
		return new NoiseColumn(BOTTOM, column);
	}

	@Override
	public void addDebugScreenInfo(final List<String> lines, final RandomState random, final BlockPos feet, final SamplerContext sampler) {
		lines.add("Valley: " + Zone.at(feet.getX(), feet.getZ()).getSerializedName());
	}

	@Override
	public void spawnOriginalMobs(final WorldGenRegion region) {
		// nothing lives here but what the valley itself sends out
	}

	@Override
	public int getMinY() {
		return BOTTOM;
	}

	@Override
	public int getGenDepth() {
		return DEPTH;
	}

	@Override
	public int getSeaLevel() {
		return ValleyShape.WATER + 1;
	}
}
