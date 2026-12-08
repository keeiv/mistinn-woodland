package life.shizune.woodland.world;

import java.util.ArrayList;
import java.util.List;
import life.shizune.woodland.registry.Wallpapers;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Walls, floors and gabled roofs, put together out of wings. Where two wings meet, the higher roof is the roof, and the
 * wall between them is shared. Room inside is written as air: a plan that says air means a place to live in.
 */
final class Carpentry {
	/** A rectangle with a wall round it, up to a row, and a ridge along x or z. */
	record Wing(int x0, int z0, int x1, int z1, int top, boolean alongX) {
		private boolean on(final int x, final int z, final int margin) {
			return x >= this.x0 - margin && x <= this.x1 + margin && z >= this.z0 - margin && z <= this.z1 + margin;
		}

		private boolean within(final int x, final int z) {
			return this.on(x, z, -1);
		}

		private boolean corner(final int x, final int z) {
			return (x == this.x0 || x == this.x1) && (z == this.z0 || z == this.z1);
		}

		/** How many rows in from the eaves a column lies; below zero when the roof does not reach it. */
		private int rise(final int x, final int z) {
			if (!this.on(x, z, 1)) {
				return -1;
			}
			return this.alongX ? Math.min(z - this.z0, this.z1 - z) + 1 : Math.min(x - this.x0, this.x1 - x) + 1;
		}

		private BlockState roof(final int x, final int z, final Look look) {
			int before = this.alongX ? z - this.z0 : x - this.x0;
			int behind = this.alongX ? this.z1 - z : this.x1 - x;
			if (before == behind) {
				return look.ridge.defaultBlockState();
			}
			Direction up = this.alongX ? before < behind ? Direction.SOUTH : Direction.NORTH : before < behind ? Direction.EAST : Direction.WEST;
			return look.roof.defaultBlockState().setValue(StairBlock.FACING, up);
		}
	}

	/** What a building is made of. */
	record Look(Block wall, Block post, Block foot, Block floor, Block roof, Block ridge, int paper) {
	}

	private Carpentry() {
	}

	/** The whole shell: a lip of grass round it, the floor, the walls up to the roof, and the room in between. */
	static void raise(final Blueprint b, final int floor, final List<Wing> wings, final Look look) {
		for (int x = wings.stream().mapToInt(Wing::x0).min().orElseThrow() - 1; x <= wings.stream().mapToInt(Wing::x1).max().orElseThrow() + 1; x++) {
			for (int z = wings.stream().mapToInt(Wing::z0).min().orElseThrow() - 1; z <= wings.stream().mapToInt(Wing::z1).max().orElseThrow() + 1; z++) {
				column(b, floor, wings, look, x, z);
			}
		}
	}

	private static void column(final Blueprint b, final int floor, final List<Wing> wings, final Look look, final int x, final int z) {
		Wing over = null;
		int height = 0;
		boolean covered = false;
		boolean within = false;
		boolean corner = false;
		for (Wing wing : wings) {
			int rise = wing.rise(x, z);
			if (rise >= 0 && (over == null || wing.top + 1 + rise > height)) {
				over = wing;
				height = wing.top + 1 + rise;
			}
			covered |= wing.on(x, z, 0);
			within |= wing.within(x, z);
			corner |= wing.corner(x, z);
		}
		if (over == null) {
			return;
		}
		for (int y = Math.min(floor, ValleyShape.ground(x, z)); y < floor; y++) {
			b.set(x, y, z, Blocks.DIRT);
		}
		if (floor > ValleyShape.GROUND || covered) {
			b.set(x, floor, z, covered ? look.floor : Blocks.GRASS_BLOCK);
		}
		for (int y = floor + 1; covered && y < height; y++) {
			if (within || corner) {
				b.set(x, y, z, within ? Blocks.AIR : look.post);
			} else {
				b.set(x, y, z, Wallpapers.on(y == floor + 1 ? look.foot : look.wall, look.paper, rooms(wings, x, y, z)));
			}
		}
		b.set(x, height, z, over.roof(x, z, look));
	}

	/** The sides of a wall that look into a room at this height. */
	private static List<Direction> rooms(final List<Wing> wings, final int x, final int y, final int z) {
		List<Direction> rooms = new ArrayList<>();
		for (Direction side : Direction.Plane.HORIZONTAL) {
			int nx = x + side.getStepX();
			int nz = z + side.getStepZ();
			if (wings.stream().anyMatch(w -> w.within(nx, nz)) && wings.stream().mapToInt(w -> w.rise(nx, nz) < 0 ? 0 : w.top + 1 + w.rise(nx, nz)).max().orElse(0) > y) {
				rooms.add(side);
			}
		}
		return rooms;
	}

	/** A door with both its halves, opening outwards to a side. */
	static void door(final Blueprint b, final int x, final int y, final int z, final Block block, final Direction out) {
		BlockState door = block.defaultBlockState().setValue(DoorBlock.FACING, out.getOpposite());
		b.set(x, y, z, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		b.set(x, y + 1, z, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
	}
}
