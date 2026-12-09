package life.shizune.woodland.world;

import java.util.Locale;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** What an isle in the fog is like: its ground, how far it reaches, and which part of the valley its small creatures remind one of. */
public enum IsleKind {
	SHELL(25, Zone.STREAM, Blocks.SAND),
	BAMBOO(28, Zone.PINEWOOD, Blocks.GRASS_BLOCK),
	CAP(27, Zone.PINEWOOD, Blocks.PODZOL),
	STEPS(27, Zone.MEADOW, Blocks.GRASS_BLOCK),
	STATION(29, Zone.MEADOW, Blocks.GRASS_BLOCK),
	SPRING(26, Zone.STREAM, Blocks.GRASS_BLOCK),
	BLOOM(28, Zone.MEADOW, Blocks.GRASS_BLOCK),
	FROST(27, Zone.PINEWOOD, Blocks.SNOW_BLOCK),
	FRUIT(27, Zone.ORCHARD, Blocks.GRASS_BLOCK),
	LANTERNS(26, Zone.MARSH, Blocks.MOSS_BLOCK),
	BOOKS(25, Zone.CLEARING, Blocks.GRASS_BLOCK),
	STAR(28, Zone.MARSH, Blocks.GRASS_BLOCK);

	final int radius;
	/** The part of the valley whose creatures also come here. */
	public final Zone akin;
	final Block top;

	IsleKind(final int radius, final Zone akin, final Block top) {
		this.radius = radius;
		this.akin = akin;
		this.top = top;
	}

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	/** The still water in the middle of some of them: how far it reaches. */
	public double pool() {
		return switch (this) {
			case SPRING -> 5.6;
			case STAR -> 8.5;
			case FROST -> 6.4;
			default -> 0.0;
		};
	}
}
