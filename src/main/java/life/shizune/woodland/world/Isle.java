package life.shizune.woodland.world;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** One of the small pieces of land adrift in the fog, by its number. They lie in a row, each in its own stretch of sea. */
public record Isle(int number) {
	/** How many there are. After that the fog has none left that nobody has seen. */
	public static final int MANY = 48;
	public static final int WATER = ValleyShape.WATER;
	/** How far from the middle somebody gets before the fog turns them round. */
	public static final double REACH = 54.0;
	private static final int APART = 320;
	private static final int DEEP = 14;
	private static final int TERRACE = 12;

	/** The one whose stretch of sea this is. */
	public static Isle at(final double x) {
		return new Isle(Math.clamp(Math.round(x / APART), 0, MANY - 1));
	}

	public IsleKind kind() {
		IsleKind[] kinds = IsleKind.values();
		return kinds[(this.number * 5 + this.number / kinds.length * 3) % kinds.length];
	}

	public int x() {
		return this.number * APART;
	}

	/** How far past where one may go a spot lies; below zero inside. */
	public double outside(final double px, final double pz) {
		return Math.hypot(px - this.x(), pz) - REACH;
	}

	/** How far inland a spot lies; below zero in the sea. */
	double inland(final int px, final int pz) {
		double far = Math.hypot(px - this.x(), pz);
		if (far > this.kind().radius + DEEP * 2) {
			return -DEEP * 2;
		}
		double shore = this.kind().radius + 6.0 * ValleyShape.noise(px * 0.05 + 7.0, pz * 0.05) + 2.2 * ValleyShape.noise(px * 0.15, pz * 0.15 + 9.0);
		return shore - far;
	}

	public int ground(final int px, final int pz) {
		double inland = this.inland(px, pz);
		if (inland < 0.0) {
			return Mth.floor(WATER - 0.4 + Math.max(-DEEP, inland * 0.75));
		}
		double far = Math.hypot(px - this.x(), pz);
		double pool = this.kind().pool();
		if (far < pool) {
			return WATER - (this.kind() == IsleKind.STAR && far < pool - 2.0 ? 3 : 1);
		}
		double hills = 1.8 * Math.max(0.0, ValleyShape.noise(px * 0.07, pz * 0.07 + 5.0)) * Math.min(1.0, inland / 9.0);
		double land = WATER + 1.0 + Math.min(1.6, inland * 0.22) + hills;
		land += switch (this.kind()) {
			case STEPS -> Math.min(TERRACE, Math.max(0.0, inland - 5.0) * 0.85);
			case STAR -> far < pool + 9.0 ? 4.5 * Math.sin((far - pool) / 9.0 * Math.PI) : 0.0;
			case SHELL -> -hills;
			case STATION, BOOKS -> -hills * 0.7;
			default -> 0.0;
		};
		return Mth.floor(pool > 0.0 && far < pool + 1.5 ? Math.min(land, WATER + 0.6) : land);
	}

	/** The highest block of ground or water. */
	public int surface(final int px, final int pz) {
		return Math.max(WATER, this.ground(px, pz));
	}

	/** Where the raft lies: the first water south of the middle. */
	public int raft() {
		int z = 10;
		while (this.ground(this.x(), z) >= WATER) {
			z++;
		}
		return z;
	}

	/** Where one steps off it. */
	public Vec3 landing() {
		return new Vec3(this.x() + 0.5, WATER + 1.0, this.raft() + 1.5);
	}
}
