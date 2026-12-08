package life.shizune.woodland.world;

import net.minecraft.util.Mth;

/**
 * The lie of the land: how high the ground is, where the water runs and stands. It is the same valley in every world,
 * because people live in it and the tale is told in its places; the seed decides its trees, flowers and grass.
 */
public final class ValleyShape {
	/** Where the stream, the ponds and the lake stand. */
	public static final int WATER = 63;
	/** Where the stream runs before it falls into the valley. */
	public static final int UPPER_WATER = 76;
	/** The row the stream falls over. */
	public static final int FALL_Z = -37;
	/** How many rows the rock beside the fall reaches into the valley. */
	private static final int CRAGS = 6;
	/** Level ground around the bell. */
	public static final int GROUND = 65;

	/** The stream's bends from north to south, as x and z; it ends in the lake. */
	private static final double[][] STREAM = {{70, -150}, {62, -80}, {60, -37}, {50, -18}, {46, 2}, {54, 26}, {70, 46}, {80, 62}};
	/** Still water: x, z, radius and depth. The lake comes first. */
	private static final double[][] POOLS = {{82, 66, 21, 7}, {17, 15, 6.5, 3}, {-64, 42, 7.5, 4}, {-34, -74, 9, 5}, {4, 84, 7.5, 4}};

	private ValleyShape() {
	}

	/** The height of the topmost block of ground, under any water. */
	public static int ground(final int x, final int z) {
		double land = land(x, z);
		double water = waterLevel(z);
		double stream = streamDistance(x, z);
		double width = 3.6 + 1.2 * noise(x * 0.05 + 40.0, z * 0.05);
		// banks slope down to the stream over eight blocks, its bed lies three under the surface
		if (stream < width + 8.0) {
			double bank = Mth.clamp((stream - width) / 8.0, 0.0, 1.0);
			double edge = water + 0.6;
			land = Math.max(edge, Mth.lerp(smooth(bank), edge, land));
			if (stream < width) {
				land = water - 1.0 - 2.4 * (1.0 - stream / width);
			}
		}
		// crags on both sides of the fall, each reaching out as far as it likes
		if (z > FALL_Z && z <= FALL_Z + CRAGS && stream > width && x > 38) {
			double reach = 1.0 + (CRAGS - 1.0) * (0.5 + 0.5 * noise(x * 0.45 + 5.0, 3.0));
			double crag = UPPER_WATER + 1.0 - (z - FALL_Z) / reach * (UPPER_WATER - WATER) - 3.0 * noise(x * 0.6, z * 0.6);
			land = Math.max(land, Mth.lerp(Mth.clamp((x - 38) / 10.0, 0.0, 1.0), land, crag));
		}
		for (double[] pool : POOLS) {
			double wobble = 1.0 + 0.14 * noise(x * 0.11 + pool[0], z * 0.11 + pool[1]);
			double far = Math.hypot(x - pool[0], z - pool[1]) / wobble;
			if (far < pool[2] + 6.0) {
				if (far < pool[2]) {
					double bed = WATER - 0.6 - pool[3] * Math.sqrt(1.0 - far / pool[2]);
					land = Math.min(land, bed);
				} else if (land >= WATER) {
					double bank = smooth((far - pool[2]) / 6.0);
					land = Math.max(WATER + 0.6, Mth.lerp(bank, WATER + 0.6, land));
				}
			}
		}
		return Mth.floor(land);
	}

	/** The water's surface in a row: high above the fall, level through the whole valley below it. */
	public static int waterLevel(final int z) {
		return z <= FALL_Z ? UPPER_WATER : WATER;
	}

	/** Whether a column holds water, and how high its topmost water block is; the ground's height where it is dry. */
	public static int surface(final int x, final int z) {
		int ground = ground(x, z);
		if (falls(x, z)) {
			return UPPER_WATER;
		}
		int water = z <= FALL_Z && streamDistance(x, z) < 12.0 ? UPPER_WATER : WATER;
		return Math.max(ground, water);
	}

	/** Whether the stream comes down in this column: the first row under the edge, wherever there is water above and below. */
	static boolean falls(final int x, final int z) {
		return z == FALL_Z + 1 && x > 38 && ground(x, z) < WATER && ground(x, z - 1) < UPPER_WATER;
	}

	/** How far a spot is from the middle of the stream. */
	public static double streamDistance(final double x, final double z) {
		double least = Double.MAX_VALUE;
		for (int i = 0; i + 1 < STREAM.length; i++) {
			double ax = STREAM[i][0];
			double az = STREAM[i][1];
			double dx = STREAM[i + 1][0] - ax;
			double dz = STREAM[i + 1][1] - az;
			double along = Mth.clamp(((x - ax) * dx + (z - az) * dz) / (dx * dx + dz * dz), 0.0, 1.0);
			least = Math.min(least, Math.hypot(x - ax - dx * along, z - az - dz * along));
		}
		return least;
	}

	private static double land(final int x, final int z) {
		double rolling = GROUND + 1.0 + 1.9 * noise(x * 0.035, z * 0.035) + 0.8 * noise(x * 0.09 + 7.0, z * 0.09);
		// the clearing is level enough to build on
		double level = smooth(Mth.clamp((Math.hypot(x, z) - 24.0) / 12.0, 0.0, 1.0));
		double land = Mth.lerp(level, GROUND + 0.5, rolling);
		// outside every part of the valley the mountains begin
		double out = Zone.outside(x, z, Zone.values().length);
		if (out > 0.0) {
			double rise = smooth(Mth.clamp(out / 46.0, 0.0, 1.0));
			land += rise * (34.0 + 12.0 * noise(x * 0.03 + 90.0, z * 0.03)) + Math.min(out, 8.0) * 0.25;
		}
		// the shelf the stream falls from
		if (z <= FALL_Z && x > 34) {
			double side = smooth(Mth.clamp((x - 34) / 14.0, 0.0, 1.0));
			double back = smooth(Mth.clamp((FALL_Z - z + 2) / 3.0, 0.0, 1.0));
			land = Math.max(land, Mth.lerp(side * back, land, UPPER_WATER + 2.0));
		}
		return Math.max(land, WATER + 0.6);
	}

	private static double smooth(final double t) {
		return t * t * (3.0 - 2.0 * t);
	}

	/** Smooth value noise between -1 and 1, the same in every world. */
	static double noise(final double x, final double z) {
		int ix = Mth.floor(x);
		int iz = Mth.floor(z);
		double fx = smooth(x - ix);
		double fz = smooth(z - iz);
		return Mth.lerp(fz, Mth.lerp(fx, hash(ix, iz), hash(ix + 1, iz)), Mth.lerp(fx, hash(ix, iz + 1), hash(ix + 1, iz + 1)));
	}

	private static double hash(final int x, final int z) {
		int h = x * 374761393 + z * 668265263;
		h = (h ^ h >>> 13) * 1274126177;
		return ((h ^ h >>> 16) & 0xFFFF) / 32767.5 - 1.0;
	}
}
