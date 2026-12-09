package life.shizune.woodland.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.jspecify.annotations.Nullable;

/** Makes the sea in the fog and the isles in it. */
public final class IsleGenerator extends ChunkGenerator {
	public static final MapCodec<IsleGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)
	).apply(i, i.stable(IsleGenerator::new)));
	private static final int BOTTOM = 0;
	private static final int DEPTH = 256;
	/** How far inland the beach goes. */
	private static final double BEACH = 2.6;

	public IsleGenerator(final BiomeSource biomes) {
		super(biomes);
	}

	@Override
	protected MapCodec<? extends ChunkGenerator> codec() {
		return CODEC;
	}

	@Override
	public ChunkGeneratorStructureState createState(final HolderLookup<StructureSet> sets, final RandomState random, final long seed) {
		return ChunkGeneratorStructureState.createForFlat(random, seed, this.getOrigin(random), this.biomeSource, Stream.empty());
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
				Isle isle = Isle.at(wx);
				int ground = isle.ground(wx, wz);
				for (int y = BOTTOM; y <= Math.max(ground, Isle.WATER); y++) {
					BlockState state = block(isle, wx, y, wz, ground);
					chunk.setBlockState(pos.set(wx, y, wz), state);
					floor.update(x, y, z, state);
					top.update(x, y, z, state);
				}
			}
		}
		return CompletableFuture.completedFuture(chunk);
	}

	private static BlockState block(final Isle isle, final int x, final int y, final int z, final int ground) {
		if (y == BOTTOM) {
			return Blocks.BEDROCK.defaultBlockState();
		}
		if (y > ground) {
			return Blocks.WATER.defaultBlockState();
		}
		if (y < ground - 3) {
			return Blocks.STONE.defaultBlockState();
		}
		double inland = isle.inland(x, z);
		IsleKind kind = isle.kind();
		double patch = ValleyShape.noise(x * 0.17 + 3.0, z * 0.17);
		if (inland < BEACH + patch) {
			return (inland < -6.0 && patch > 0.3 ? Blocks.GRAVEL : Blocks.SAND).defaultBlockState();
		}
		if (ground < Isle.WATER) {
			return (kind == IsleKind.STAR ? Blocks.CALCITE : kind == IsleKind.FROST ? Blocks.PACKED_ICE : Blocks.TUFF).defaultBlockState();
		}
		boolean drop = Math.min(Math.min(isle.ground(x - 1, z), isle.ground(x + 1, z)), Math.min(isle.ground(x, z - 1), isle.ground(x, z + 1))) < y;
		if (kind == IsleKind.STEPS && drop && y > Isle.WATER + 2) {
			return (patch > 0.15 ? Blocks.MOSS_BLOCK : patch < -0.3 ? Blocks.ANDESITE : Blocks.MOSSY_COBBLESTONE).defaultBlockState();
		}
		if (kind == IsleKind.STAR && drop && y > Isle.WATER + 1) {
			return (patch > 0.0 ? Blocks.CALCITE : Blocks.MOSS_BLOCK).defaultBlockState();
		}
		if (y < ground) {
			return (kind == IsleKind.SHELL ? Blocks.SANDSTONE : Blocks.DIRT).defaultBlockState();
		}
		return (patch > 0.42 && kind != IsleKind.SHELL && kind != IsleKind.FROST ? Blocks.MOSS_BLOCK : kind.top).defaultBlockState();
	}

	@Override
	public void applyBiomeDecoration(final WorldGenLevel level, final ChunkAccess chunk, final StructureManager structures) {
		IsleWork.of(Isle.at(chunk.getPos().getMiddleBlockX())).write(level, chunk.getPos());
	}

	@Override
	public int getBaseHeight(final int x, final int z, final Heightmap.Types type, final LevelHeightAccessor heights, final RandomState random) {
		Isle isle = Isle.at(x);
		return (type == Heightmap.Types.OCEAN_FLOOR_WG || type == Heightmap.Types.OCEAN_FLOOR ? isle.ground(x, z) : isle.surface(x, z)) + 1;
	}

	@Override
	public NoiseColumn getBaseColumn(final int x, final int z, final LevelHeightAccessor heights, final RandomState random) {
		Isle isle = Isle.at(x);
		int ground = isle.ground(x, z);
		BlockState[] column = new BlockState[Math.max(ground, Isle.WATER) + 1 - BOTTOM];
		for (int y = BOTTOM; y < BOTTOM + column.length; y++) {
			column[y - BOTTOM] = block(isle, x, y, z, ground);
		}
		return new NoiseColumn(BOTTOM, column);
	}

	@Override
	public void addDebugScreenInfo(final List<String> lines, final RandomState random, final BlockPos feet, final SamplerContext sampler) {
		lines.add("Isle: " + Isle.at(feet.getX()).number() + " " + Isle.at(feet.getX()).kind().id());
	}

	@Override
	public void spawnOriginalMobs(final WorldGenRegion region) {
		// nothing lives here but what drifts in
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
		return Isle.WATER + 1;
	}
}
