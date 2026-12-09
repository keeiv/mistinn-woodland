package life.shizune.woodland.world;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import life.shizune.woodland.home.LampBlock;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Puts things on an isle: what every isle has, and the tools its own makers use. The same number gives the same isle every time. */
class IsleWork {
	static final int W = Isle.WATER;
	private static final Map<Integer, Blueprint> DONE = new ConcurrentHashMap<>();

	final Isle isle;
	final int x;
	final Blueprint b = new Blueprint();
	final RandomSource dice;
	/** Columns something already stands on. */
	private final Set<Long> taken = new HashSet<>();

	IsleWork(final Isle isle) {
		this.isle = isle;
		this.x = isle.x();
		this.dice = RandomSource.create(isle.number() * 7919L + 31L);
	}

	static Blueprint of(final Isle isle) {
		return DONE.computeIfAbsent(isle.number(), n -> {
			IsleSights work = new IsleSights(isle);
			work.raft();
			work.way();
			work.sights();
			return work.b.done();
		});
	}

	/** Where the crate washed up: on the raft's side of the isle, a few steps from where one lands. */
	static BlockPos crate(final Isle isle) {
		int z = isle.raft() - 5;
		return new BlockPos(isle.x() - 4, isle.ground(isle.x() - 4, z) + 1, z);
	}

	void raft() {
		int raft = this.isle.raft();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = 0; dz < 4; dz++) {
				this.set(dx, W, raft + dz, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
			}
		}
		this.set(1, W + 1, raft + 3, WoodlandBlocks.LANDING_BELL);
		this.keep(-2, raft - 9, 2, raft + 4);
		BlockPos crate = crate(this.isle);
		this.keep(crate.getX() - this.x - 1, crate.getZ() - 1, crate.getX() - this.x + 1, crate.getZ() + 1);
		this.b.set(crate.getX(), crate.getY(), crate.getZ(), Blocks.BARREL);
	}

	/** Steps up out of a pool on the raft's side, so nobody who falls in has to stay. */
	void way() {
		int from = Mth.ceil(this.isle.kind().pool()) - 1;
		for (int dz = from; dz < this.isle.raft() && from > 0; dz++) {
			for (int dx = -1; dx <= 1; dx++) {
				int step = W + Math.max(0, dz - from - 1);
				int ground = this.g(dx, dz);
				if (ground > step) {
					this.set(dx, step, dz, this.dice.nextInt(3) == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE);
					this.up(dx, step + 1, ground + 2, dz, Blocks.AIR);
				}
			}
		}
	}

	void keep(final int x0, final int z0, final int x1, final int z1) {
		for (int dx = x0; dx <= x1; dx++) {
			for (int dz = z0; dz <= z1; dz++) {
				this.taken.add(BlockPos.asLong(dx, 0, dz));
			}
		}
	}

	int g(final int dx, final int dz) {
		return this.isle.ground(this.x + dx, dz);
	}

	void set(final int dx, final int y, final int dz, final BlockState state) {
		this.b.set(this.x + dx, y, dz, state);
	}

	void set(final int dx, final int y, final int dz, final Block block) {
		this.b.set(this.x + dx, y, dz, block);
	}

	/** Upright, from one height to another. */
	void up(final int dx, final int from, final int to, final int dz, final Block block) {
		for (int y = from; y <= to; y++) {
			this.set(dx, y, dz, block);
		}
	}

	/** Level ground for something to stand on: filled up to here, and air above. */
	void level(final int dx, final int dz, final int y, final int clear, final Block ground) {
		this.up(dx, Math.min(y, this.g(dx, dz)), y, dz, ground);
		this.up(dx, y + 1, y + clear, dz, Blocks.AIR);
	}

	/** Dry, and with nothing near it. */
	boolean free(final int dx, final int dz, final int round) {
		for (int i = -round; i <= round; i++) {
			for (int j = -round; j <= round; j++) {
				if (this.taken.contains(BlockPos.asLong(dx + i, 0, dz + j))) {
					return false;
				}
			}
		}
		return this.g(dx, dz) > W && !this.b.blocks().containsKey(new BlockPos(this.x + dx, this.g(dx, dz) + 1, dz));
	}

	/** Does something at random places with enough room round them. */
	void scatter(final int many, final double least, final double most, final int room, final BiConsumer<Integer, Integer> what) {
		int done = 0;
		for (int tries = 0; tries < many * 30 && done < many; tries++) {
			double turn = this.dice.nextDouble() * Mth.TWO_PI;
			double far = least + (most - least) * Math.sqrt(this.dice.nextDouble());
			int dx = Mth.floor(Math.cos(turn) * far);
			int dz = Mth.floor(Math.sin(turn) * far);
			if (this.free(dx, dz, room) && this.isle.inland(this.x + dx, dz) > 1.0) {
				this.keep(dx, dz, dx, dz);
				what.accept(dx, dz);
				done++;
			}
		}
	}

	/** Small plants, wherever there is earth for them. */
	void low(final int many, final Block... plants) {
		this.scatter(many * 3, 0.0, 30.0, 0, (dx, dz) -> {
			if (this.isle.inland(this.x + dx, dz) > 4.0) {
				this.plant(dx, dz, plants[this.dice.nextInt(plants.length)].defaultBlockState());
			}
		});
	}

	void plant(final int dx, final int dz, final BlockState plant) {
		this.set(dx, this.g(dx, dz) + 1, dz, plant);
	}

	void leaf(final int dx, final int y, final int dz, final BlockState leaves) {
		if (y > this.g(dx, dz) && !this.b.blocks().containsKey(new BlockPos(this.x + dx, y, dz))) {
			this.set(dx, y, dz, leaves.hasProperty(LeavesBlock.PERSISTENT) ? leaves.setValue(LeavesBlock.PERSISTENT, true) : leaves);
		}
	}

	/** A round crown on a trunk; says at what height one could hang something under it. */
	int tree(final int dx, final int dz, final Block log, final Block leaves, final int tall, final double wide) {
		int y = this.g(dx, dz) + 1;
		this.up(dx, y, y + tall - 1, dz, log);
		int out = Mth.ceil(wide) + 1;
		for (int dy = -2; dy <= 2; dy++) {
			double round = wide * Math.sqrt(1.0 - dy * dy / 7.5) - (dy == -2 ? 0.6 : 0.0);
			for (int i = -out; i <= out; i++) {
				for (int j = -out; j <= out; j++) {
					if (Math.hypot(i, j) <= round + 0.6 * ValleyShape.noise((dx + i) * 0.9 + dy * 3.1, (dz + j) * 0.9)) {
						this.leaf(dx + i, y + tall + dy - 1, dz + j, leaves.defaultBlockState());
					}
				}
			}
		}
		return y + tall - 4;
	}

	void pine(final int dx, final int dz, final int tall, final boolean snow) {
		int y = this.g(dx, dz) + 1;
		this.up(dx, y, y + tall - 1, dz, Blocks.SPRUCE_LOG);
		for (int i = 2; i <= tall; i++) {
			int round = i == tall ? 0 : i % 2 == 0 ? Math.min(3, (tall - i + 2) / 2) : Math.min(2, (tall - i + 1) / 2);
			for (int a = -round; a <= round; a++) {
				for (int c = -round; c <= round; c++) {
					if (Math.abs(a) + Math.abs(c) <= round + (round > 1 ? 1 : 0)) {
						this.leaf(dx + a, y + i, dz + c, Blocks.SPRUCE_LEAVES.defaultBlockState());
					}
				}
			}
		}
		for (int a = -4; a <= 4 && snow; a++) {
			for (int c = -4; c <= 4; c++) {
				this.cap(dx + a, dz + c, y + tall + 1);
			}
		}
	}

	/** Snow on the highest needles of a column. */
	private void cap(final int dx, final int dz, final int from) {
		for (int y = from; y > from - 10; y--) {
			BlockState there = this.b.blocks().get(new BlockPos(this.x + dx, y, dz));
			if (there != null) {
				if (there.is(Blocks.SPRUCE_LEAVES)) {
					this.set(dx, y + 1, dz, Blocks.SNOW);
				}
				return;
			}
		}
	}

	void boulder(final int dx, final int dz, final Block... stone) {
		int y = this.g(dx, dz);
		for (BlockPos at : BlockPos.betweenClosed(dx - 1, y, dz - 1, dx + 1, y + 1, dz + 1)) {
			if (Math.abs(at.getX() - dx) + Math.abs(at.getZ() - dz) + (at.getY() - y) * 1.4 < 1.5 + this.dice.nextDouble()) {
				this.set(at.getX(), at.getY(), at.getZ(), stone[this.dice.nextInt(stone.length)]);
			}
		}
	}

	static BlockState hung() {
		return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
	}

	static BlockState facing(final Block block, final Direction way) {
		return block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, way);
	}

	static BlockState lit(final String lamp) {
		return Furniture.of(lamp).defaultBlockState().setValue(LampBlock.LIT, true);
	}
}
