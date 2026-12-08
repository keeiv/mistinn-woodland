package life.shizune.woodland.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** Which biome lies where: one for each part of the valley in {@link Zone}'s order, and the deep mist around them all. */
public final class ValleyBiomes extends BiomeSource implements BiomeResolver {
	public static final MapCodec<ValleyBiomes> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Biome.CODEC.listOf(Zone.values().length + 1, Zone.values().length + 1).fieldOf("biomes").forGetter(s -> s.biomes)
	).apply(i, i.stable(ValleyBiomes::new)));
	/** How far past the valley's rim its own woods go on before the deep mist takes over. */
	private static final double RIM = 5.0;

	private final List<Holder<Biome>> biomes;

	public ValleyBiomes(final List<Holder<Biome>> biomes) {
		this.biomes = biomes;
	}

	@Override
	protected MapCodec<ValleyBiomes> codec() {
		return CODEC;
	}

	@Override
	protected Stream<Holder<Biome>> collectPossibleBiomes() {
		return this.biomes.stream();
	}

	@Override
	public BiomeResolver createResolver(final Climate.Sampler sampler) {
		return this;
	}

	@Override
	public Holder<Biome> getNoiseBiome(final int quartX, final int quartY, final int quartZ) {
		double x = quartX * 4 + 2;
		double z = quartZ * 4 + 2;
		if (Zone.outside(x, z, Zone.values().length) > RIM) {
			return this.biomes.getLast();
		}
		return this.biomes.get(Zone.at(x, z).ordinal());
	}
}
