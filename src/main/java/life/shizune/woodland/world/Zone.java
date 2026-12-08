package life.shizune.woodland.world;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/**
 * The parts of the valley, in the order the bell comes to carry over them. Each is a round piece of ground; together
 * they make the valley, and everything outside them is fog held in by the mountains.
 */
public enum Zone implements StringRepresentable {
	CLEARING(0, 0, 34),
	STREAM(50, -8, 34),
	MEADOW(-50, 26, 38),
	PINEWOOD(-22, -62, 40),
	ORCHARD(10, 66, 36),
	MARSH(78, 62, 42);

	public static final Codec<Zone> CODEC = StringRepresentable.fromEnum(Zone::values);

	/** The middle of the whole valley. */
	static final double CENTRE_X = 16.0;
	static final double CENTRE_Z = 1.0;

	public final int x;
	public final int z;
	public final int radius;

	Zone(final int x, final int z, final int radius) {
		this.x = x;
		this.z = z;
		this.radius = radius;
	}

	/** How far outside this part of the valley a spot lies, in blocks; below zero inside it. */
	public double outside(final double px, final double pz) {
		return Math.hypot(px - this.x, pz - this.z) - this.radius;
	}

	/** The part a spot belongs to: the one it lies deepest in, measured by each part's size. */
	public static Zone at(final double px, final double pz) {
		Zone best = CLEARING;
		double least = Double.MAX_VALUE;
		for (Zone zone : values()) {
			double share = Math.hypot(px - zone.x, pz - zone.z) / zone.radius;
			if (share < least) {
				least = share;
				best = zone;
			}
		}
		return best;
	}

	/** How far outside the first parts of the valley a spot lies, counting as many parts as the bell carries over. */
	public static double outside(final double px, final double pz, final int parts) {
		double least = Double.MAX_VALUE;
		for (int i = 0; i < Math.min(parts, values().length); i++) {
			least = Math.min(least, values()[i].outside(px, pz));
		}
		return least;
	}

	@Override
	public String getSerializedName() {
		return this.name().toLowerCase(Locale.ROOT);
	}
}
