package life.shizune.woodland.world;

import life.shizune.woodland.garden.BurrLeavesBlock;
import life.shizune.woodland.garden.Hue;
import life.shizune.woodland.garden.VegetableBlock;
import life.shizune.woodland.home.LampBlock;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.Plants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BambooLeaves;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.SlabType;

/** What there is to see on each kind of isle. */
final class IsleSights extends IsleWork {
	IsleSights(final Isle isle) {
		super(isle);
	}

	void sights() {
		switch (this.isle.kind()) {
			case SHELL -> this.shell();
			case BAMBOO -> this.bamboo();
			case CAP -> this.caps();
			case STEPS -> this.steps();
			case STATION -> this.station();
			case SPRING -> this.spring();
			case BLOOM -> this.bloom();
			case FROST -> this.frost();
			case FRUIT -> this.fruit();
			case LANTERNS -> this.lanterns();
			case BOOKS -> this.books();
			case STAR -> this.star();
		}
	}

	private void shell() {
		this.boat(3, -3);
		this.scatter(5, 8.0, 18.0, 3, this::palm);
		this.scatter(8, 6.0, 24.0, 1, (dx, dz) -> {
			Direction.Axis way = this.dice.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z;
			for (int i = 0; i < 2 + this.dice.nextInt(2); i++) {
				int lx = way == Direction.Axis.X ? dx + i : dx;
				int lz = way == Direction.Axis.Z ? dz + i : dz;
				this.plant(lx, lz, Blocks.STRIPPED_PALE_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, way));
			}
		});
		this.scatter(9, 4.0, 24.0, 1, (dx, dz) -> {
			int ground = this.g(dx, dz);
			for (Direction side : Direction.Plane.HORIZONTAL) {
				this.up(dx + side.getStepX(), Math.min(ground, this.g(dx + side.getStepX(), dz + side.getStepZ())), ground, dz + side.getStepZ(), Blocks.SAND);
			}
			this.set(dx, ground, dz, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + this.dice.nextInt(3)).setValue(BlockStateProperties.WATERLOGGED, true));
		});
		this.low(16, Blocks.SHORT_DRY_GRASS, Blocks.TALL_DRY_GRASS);
	}

	/** A palm of sorts: it leans out to sea and carries its leaves in a star. */
	private void palm(final int dx, final int dz) {
		int y = this.g(dx, dz) + 1;
		int tall = 5 + this.dice.nextInt(3);
		int at = dx;
		for (int i = 0; i < tall; i++) {
			if (i == 2 || i == 4) {
				at += dx > 0 ? 1 : -1;
			}
			this.set(at, y + i, dz, Blocks.STRIPPED_JUNGLE_WOOD);
		}
		BlockState leaves = Blocks.JUNGLE_LEAVES.defaultBlockState();
		for (int i = -3; i <= 3; i++) {
			int drop = Math.abs(i) == 3 ? 1 : 0;
			this.leaf(at + i, y + tall - drop, dz, leaves);
			this.leaf(at, y + tall - drop, dz + i, leaves);
			if (Math.abs(i) < 3) {
				this.leaf(at + i, y + tall - Math.abs(i) / 2, dz + i, leaves);
				this.leaf(at + i, y + tall - Math.abs(i) / 2, dz - i, leaves);
			}
		}
	}

	/** An old boat somebody pulled up, with flowers for a crew. */
	private void boat(final int bx, final int bz) {
		int y = this.g(bx, bz) + 1;
		for (int i = -3; i <= 3; i++) {
			boolean end = Math.abs(i) == 3;
			for (int j = -1; j <= 1; j++) {
				this.level(bx + i, bz + j, y - 1, 2, Blocks.SAND);
				if (j == 0) {
					this.set(bx + i, y, bz, end ? Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, i > 0 ? Direction.EAST : Direction.WEST)
						: Blocks.GRASS_BLOCK.defaultBlockState());
				} else if (!end) {
					this.set(bx + i, y, bz + j, facing(Blocks.SPRUCE_TRAPDOOR, j > 0 ? Direction.NORTH : Direction.SOUTH).setValue(TrapDoorBlock.OPEN, true));
				}
			}
			if (!end && i != 0) {
				this.set(bx + i, y + 1, bz, i % 2 == 0 ? Blocks.PINK_TULIP : Blocks.OXEYE_DAISY);
			}
		}
		this.up(bx, y, y + 3, bz, Blocks.SPRUCE_FENCE);
		this.set(bx, y + 4, bz, Blocks.LANTERN);
		this.keep(bx - 4, bz - 2, bx + 4, bz + 2);
	}

	private void bamboo() {
		int hx = -6;
		int hz = -8;
		int y = this.g(hx, hz);
		this.keep(hx - 4, hz - 4, hx + 4, hz + 5);
		for (int i = -3; i <= 3; i++) {
			for (int j = -3; j <= 3; j++) {
				int step = Math.max(Math.abs(i), Math.abs(j));
				this.level(hx + i, hz + j, y, 8, Blocks.MOSS_BLOCK);
				this.set(hx + i, y + 1, hz + j, step == 3 ? Blocks.BAMBOO_SLAB : Blocks.BAMBOO_MOSAIC);
				this.set(hx + i, y + 7 - (step + 1) / 2, hz + j, Blocks.BAMBOO_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, step % 2 == 0 ? SlabType.BOTTOM : SlabType.TOP));
			}
		}
		for (int i = -2; i <= 2; i += 4) {
			this.up(hx + i, y + 2, y + 5, hz - 2, Blocks.BAMBOO_FENCE);
			this.up(hx + i, y + 2, y + 5, hz + 2, Blocks.BAMBOO_FENCE);
		}
		this.set(hx, y + 2, hz, Furniture.of("stump_table"));
		this.set(hx, y + 3, hz, Furniture.of("candle_dish").defaultBlockState().setValue(LampBlock.LIT, true));
		this.set(hx - 1, y + 2, hz, Furniture.of("moss_cushion"));
		this.set(hx + 1, y + 2, hz, Furniture.of("moss_cushion"));
		this.set(hx, y + 6, hz, hung());
		// a path winds down from it to the raft
		for (int z = hz + 4; z < this.isle.raft() - 1; z++) {
			int px = Mth.floor(Mth.lerp((z - hz - 4.0) / (this.isle.raft() - hz - 5.0), hx, 0.0) + Math.sin(z * 0.45) * 1.6);
			this.set(px, this.g(px, z), z, Blocks.DIRT_PATH);
			this.set(px, this.g(px, z) + 1, z, Blocks.AIR);
			this.keep(px - 1, z, px + 1, z);
			if (Math.floorMod(z, 6) == 0) {
				this.plant(px + 2, z, lit("stone_lantern"));
				this.keep(px + 2, z, px + 2, z);
			}
		}
		this.scatter(210, 2.0, 27.0, 0, (dx, dz) -> {
			int ground = this.g(dx, dz);
			int tall = 6 + this.dice.nextInt(7);
			this.set(dx, ground, dz, Blocks.PODZOL);
			for (int i = 1; i <= tall; i++) {
				BambooLeaves leaves = i >= tall - 1 ? BambooLeaves.LARGE : i >= tall - 3 ? BambooLeaves.SMALL : BambooLeaves.NONE;
				this.set(dx, ground + i, dz, Blocks.BAMBOO.defaultBlockState().setValue(BambooStalkBlock.AGE, 1).setValue(BambooStalkBlock.LEAVES, leaves).setValue(BambooStalkBlock.STAGE, 1));
			}
		});
		this.low(70, Blocks.FERN, Blocks.SHORT_GRASS, Blocks.MOSS_CARPET);
	}

	private void caps() {
		this.plant(0, 0, Furniture.of("stump_table").defaultBlockState());
		this.plant(1, 0, Furniture.of("bark_stool").defaultBlockState());
		this.plant(-1, 0, Furniture.of("bark_stool").defaultBlockState());
		this.keep(-1, 0, 1, 0);
		this.scatter(12, 4.0, 23.0, 3, (dx, dz) -> {
			int ground = this.g(dx, dz);
			int tall = 5 + this.dice.nextInt(6);
			boolean red = this.dice.nextInt(3) == 0;
			BlockState cap = (red ? Blocks.RED_MUSHROOM_BLOCK : Blocks.BROWN_MUSHROOM_BLOCK).defaultBlockState();
			this.up(dx, ground + 1, ground + tall - 1, dz, Blocks.MUSHROOM_STEM);
			int round = red ? 2 : 3 + this.dice.nextInt(2);
			for (int i = -round; i <= round; i++) {
				for (int j = -round; j <= round; j++) {
					double far = Math.hypot(i, j);
					if (far < round + 0.4) {
						this.leaf(dx + i, ground + tall + (red && far < 1.5 ? 1 : 0), dz + j, cap);
					}
					if (far >= round - 0.6 && far < round + 0.4) {
						this.leaf(dx + i, ground + tall - 1, dz + j, cap);
					}
				}
			}
			this.leaf(dx + 1, ground + tall - 1, dz, Blocks.SHROOMLIGHT.defaultBlockState());
			this.leaf(dx - 1, ground + tall - 1, dz, Blocks.SHROOMLIGHT.defaultBlockState());
		});
		this.low(60, Blocks.RED_MUSHROOM, Blocks.BROWN_MUSHROOM, Blocks.BROWN_MUSHROOM, Blocks.FERN);
		this.low(30, Blocks.MOSS_CARPET);
	}

	/** Terraces, one old tree at the top, and a bench under it. */
	private void steps() {
		int y = this.g(0, -1) + 1;
		for (int i = -1; i <= 0; i++) {
			this.up(i, y - 2, y + 6, -2, Blocks.CHERRY_WOOD);
			this.up(i, y - 2, y + 6, -1, Blocks.CHERRY_WOOD);
		}
		for (int[] limb : new int[][] {{4, 0, 6}, {-5, -2, 7}, {1, -6, 7}, {0, 3, 8}, {0, -1, 9}}) {
			for (int i = 0; i <= 6; i++) {
				this.leaf(limb[0] * i / 6, y + 5 + (limb[2] - 5) * i / 6, -1 + (limb[1] + 1) * i / 6, Blocks.CHERRY_WOOD.defaultBlockState());
			}
			for (BlockPos at : BlockPos.betweenClosed(-4, -1, -4, 4, 2, 4)) {
				double edge = 3.4 + 0.7 * ValleyShape.noise((limb[0] + at.getX()) * 0.8, (limb[1] + at.getZ()) * 0.8 + at.getY());
				if (Math.hypot(at.getX(), at.getZ()) + Math.abs(at.getY()) * 0.9 < edge) {
					this.leaf(limb[0] + at.getX(), y + limb[2] + at.getY(), limb[1] + at.getZ(), Blocks.CHERRY_LEAVES.defaultBlockState());
				}
			}
		}
		this.keep(-3, -4, 3, 3);
		for (int i = -1; i <= 1; i++) {
			this.plant(i, 2, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
		}
		this.scatter(9, 10.0, 24.0, 2, (dx, dz) -> this.boulder(dx, dz, Blocks.MOSSY_COBBLESTONE, Blocks.ANDESITE, Blocks.MOSS_BLOCK));
		this.scatter(5, 15.0, 24.0, 3, (dx, dz) -> this.tree(dx, dz, Blocks.OAK_LOG, Blocks.AZALEA_LEAVES, 4, 2.0));
		this.low(70, Blocks.SHORT_GRASS, Blocks.FERN, Blocks.PINK_PETALS, Blocks.AZURE_BLUET);
	}

	/** A stop on a line that runs out into the sea both ways. */
	private void station() {
		int rail = -4;
		int y = W + 2;
		for (int dx = -46; dx <= 46; dx++) {
			boolean sea = this.g(dx, rail) < W + 1;
			for (int dz = rail - 1; dz <= rail + 1; dz++) {
				if (!sea) {
					this.level(dx, dz, y, 4, this.dice.nextInt(4) == 0 ? Blocks.MOSS_BLOCK : Blocks.GRAVEL);
				}
			}
			if (sea) {
				this.set(dx, y, rail, Blocks.SPRUCE_PLANKS);
				if (dx % 5 == 0) {
					this.up(dx, this.g(dx, rail) + 1, y - 1, rail, Blocks.STRIPPED_SPRUCE_WOOD);
				}
			}
			this.set(dx, y + 1, rail, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST));
		}
		this.keep(-32, rail - 2, 32, rail + 2);
		this.platform(rail + 2, y);
		this.keep(-10, rail + 1, 10, rail + 8);
		this.scatter(6, 12.0, 25.0, 3, (dx, dz) -> this.tree(dx, dz, Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, 6, 2.2));
		this.low(100, Blocks.SHORT_GRASS, Blocks.CORNFLOWER, Blocks.AZURE_BLUET, Blocks.SHORT_GRASS);
	}

	/** A bench under a small roof, the name of the stop, and a lamp at either end. */
	private void platform(final int from, final int y) {
		for (int dx = -8; dx <= 8; dx++) {
			for (int dz = from; dz <= from + 3; dz++) {
				this.level(dx, dz, y, 6, Blocks.DIRT);
				this.set(dx, y + 1, dz, dz == from ? Blocks.SMOOTH_STONE : this.dice.nextInt(5) == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS);
			}
			this.level(dx, from + 4, y, 4, Blocks.DIRT);
			this.set(dx, y + 1, from + 4, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
		}
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = from + 1; dz <= from + 3; dz++) {
				this.set(dx, y + 5, dz, Blocks.DARK_OAK_SLAB);
			}
			if (Math.abs(dx) < 3) {
				this.up(dx, y + 2, y + 4, from + 3, Blocks.SPRUCE_PLANKS);
				this.set(dx, y + 2, from + 2, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
			} else {
				this.up(dx, y + 2, y + 4, from + 3, Blocks.STRIPPED_DARK_OAK_LOG);
				this.up(dx, y + 2, y + 4, from + 1, Blocks.DARK_OAK_FENCE);
			}
		}
		this.set(0, y + 4, from + 2, hung());
		this.set(5, y + 2, from + 2, facing(Furniture.of("station_sign"), Direction.NORTH));
		for (int dx = -7; dx <= 7; dx += 14) {
			this.up(dx, y + 2, y + 4, from + 2, Blocks.DARK_OAK_FENCE);
			this.set(dx, y + 5, from + 2, Blocks.LANTERN);
		}
	}

	private void spring() {
		double pool = this.isle.kind().pool();
		for (int i = 0; i < 30; i++) {
			double turn = i / 30.0 * Mth.TWO_PI;
			// the side towards the raft stays open
			if (turn < 1.1 || turn > 2.05) {
				int dx = Mth.floor(Math.cos(turn) * (pool + 0.9) + 0.5);
				int dz = Mth.floor(Math.sin(turn) * (pool + 0.9) + 0.5);
				this.set(dx, this.g(dx, dz) + 1, dz, this.dice.nextInt(3) == 0 ? Blocks.MOSSY_COBBLESTONE : this.dice.nextBoolean() ? Blocks.SMOOTH_BASALT : Blocks.TUFF);
			}
		}
		this.keep(-8, -8, 8, 8);
		int sx = -12;
		int y = this.g(sx, 0);
		this.keep(sx - 3, -3, sx + 2, 3);
		for (int dz = -2; dz <= 2; dz++) {
			for (int dx = -2; dx <= 1; dx++) {
				this.level(sx + dx, dz, y, 5, Blocks.SPRUCE_PLANKS);
				this.set(sx + dx, y + 4, dz, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, dx < 0 ? SlabType.BOTTOM : SlabType.TOP));
			}
			this.up(sx - 2, y + 1, y + 3, dz, Blocks.STRIPPED_SPRUCE_WOOD);
		}
		for (int dz = -2; dz <= 2; dz += 4) {
			this.up(sx + 1, y + 1, y + 3, dz, Blocks.SPRUCE_FENCE);
			this.set(sx, y + 1, dz, Furniture.of("cedar_tub"));
			this.set(sx - 1, y + 1, dz, Furniture.of("cedar_tub"));
		}
		this.set(sx - 1, y + 1, 0, facing(Furniture.of("indigo_cushion"), Direction.EAST));
		this.scatter(8, 12.0, 23.0, 3, (dx, dz) ->
			this.tree(dx, dz, Blocks.DARK_OAK_LOG, this.dice.nextBoolean() ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES, 4 + this.dice.nextInt(2), 2.3));
		this.scatter(7, 9.0, 24.0, 2, (dx, dz) -> this.boulder(dx, dz, Blocks.SMOOTH_BASALT, Blocks.TUFF, Blocks.MOSSY_COBBLESTONE));
		this.low(70, Blocks.FERN, Blocks.SHORT_GRASS, Blocks.MOSS_CARPET);
	}

	/** Rings of one colour each, with grass to walk on between them. */
	private void bloom() {
		this.tree(0, -1, Blocks.OAK_LOG, Blocks.FLOWERING_AZALEA_LEAVES, 6, 3.4);
		this.keep(-1, -2, 1, 0);
		this.plant(2, 1, Furniture.of("picnic_mat").defaultBlockState());
		this.keep(2, 1, 2, 1);
		int hues = Hue.values().length - 1;
		for (int dx = -26; dx <= 26; dx++) {
			for (int dz = -26; dz <= 26; dz++) {
				double bent = Math.hypot(dx, dz + 1) + 1.3 * Math.sin(Math.atan2(dz, dx) * 5.0 + this.isle.number()) - 4.0;
				int ring = Mth.floor(bent / 2.6);
				if (ring >= 0 && bent - ring * 2.6 < 1.5 && this.free(dx, dz, 0) && this.isle.inland(this.x + dx, dz) > 4.0 && this.dice.nextInt(5) > 0) {
					Hue hue = Hue.values()[(ring + this.isle.number()) % hues];
					this.set(dx, this.g(dx, dz), dz, Blocks.GRASS_BLOCK);
					this.plant(dx, dz, Plants.flower(hue, Plants.KINDS.get((ring + this.isle.number()) % Plants.KINDS.size())).defaultBlockState());
				}
			}
		}
		this.low(30, Blocks.SHORT_GRASS);
	}

	private void frost() {
		for (int dx = -7; dx <= 7; dx++) {
			for (int dz = -7; dz <= 7; dz++) {
				if (Math.hypot(dx, dz) < this.isle.kind().pool()) {
					this.set(dx, W, dz, Blocks.ICE);
				}
			}
		}
		this.keep(-8, -8, 8, 8);
		int y = this.g(0, -13);
		for (BlockPos at : BlockPos.betweenClosed(-4, 0, -4, 4, 4, 4)) {
			double far = Math.sqrt(at.getX() * at.getX() + at.getY() * at.getY() * 1.1 + at.getZ() * at.getZ());
			if (far < 4.3) {
				if (at.getY() == 0) {
					this.up(at.getX(), Math.min(y, this.g(at.getX(), at.getZ() - 13)), y, at.getZ() - 13, Blocks.SPRUCE_PLANKS);
				}
				boolean door = at.getZ() > 2 && at.getX() == 0 && at.getY() < 2;
				this.set(at.getX(), y + 1 + at.getY(), at.getZ() - 13, far > 3.2 && !door ? Blocks.SNOW_BLOCK : Blocks.AIR);
			}
		}
		this.set(0, y + 1, -14, Blocks.CAMPFIRE);
		this.set(2, y + 1, -13, facing(Furniture.of("indigo_cushion"), Direction.WEST));
		this.set(-2, y + 1, -13, facing(Furniture.of("indigo_cushion"), Direction.EAST));
		this.keep(-5, -18, 5, -8);
		this.scatter(3, 9.0, 18.0, 1, (dx, dz) -> this.plant(dx, dz, facing(Furniture.of("snowman"), Direction.from2DDataValue(this.dice.nextInt(4)))));
		this.scatter(13, 9.0, 24.0, 2, (dx, dz) -> this.pine(dx, dz, 6 + this.dice.nextInt(5), true));
		this.scatter(90, 8.0, 26.0, 0, (dx, dz) -> this.plant(dx, dz, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + this.dice.nextInt(2))));
	}

	private void fruit() {
		this.plant(0, 0, Furniture.of("picnic_basket").defaultBlockState());
		this.plant(1, 0, Furniture.of("picnic_mat").defaultBlockState());
		this.plant(-2, 0, Furniture.of("straw_hive").defaultBlockState());
		this.keep(-2, -1, 2, 1);
		this.scatter(10, 5.0, 23.0, 2, (dx, dz) -> {
			int ground = this.g(dx, dz);
			this.up(dx, ground + 1, ground + 4, dz, Blocks.OAK_LOG);
			int nuts = 0;
			for (BlockPos at : BlockPos.betweenClosed(-2, 3, -2, 2, 6, 2)) {
				if (Math.hypot(at.getX(), at.getZ()) + Math.abs(at.getY() - 4) * 0.8 < 2.4) {
					boolean bears = nuts < 4 && this.dice.nextInt(4) == 0;
					nuts += bears ? 1 : 0;
					this.leaf(dx + at.getX(), ground + at.getY(), dz + at.getZ(), Plants.BURR_LEAVES.defaultBlockState().setValue(BurrLeavesBlock.NUTS, bears ? 1 : 0));
				}
			}
		});
		this.scatter(10, 4.0, 24.0, 0, (dx, dz) -> this.plant(dx, dz, (this.dice.nextBoolean() ? Blocks.PUMPKIN : Blocks.MELON).defaultBlockState()));
		this.scatter(14, 4.0, 24.0, 0, (dx, dz) -> {
			String crop = Plants.CROPS.get(this.dice.nextInt(Plants.CROPS.size()));
			this.set(dx, this.g(dx, dz), dz, Blocks.GRASS_BLOCK);
			this.plant(dx, dz, Plants.vegetable(crop).defaultBlockState().setValue(VegetableBlock.AGE, VegetableBlock.RIPE));
		});
		this.low(80, Blocks.SHORT_GRASS, Blocks.DANDELION, Blocks.SHORT_GRASS, Blocks.POPPY);
	}

	private void lanterns() {
		for (int z = this.isle.raft() - 2; z > -6; z--) {
			int px = Mth.floor(Math.sin(z * 0.4) * 2.0);
			if (this.g(px, z) > W) {
				this.set(px, this.g(px, z), z, Blocks.DIRT_PATH);
				if (Math.floorMod(z, 3) == 0) {
					this.plant(px + 1, z, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 1 + this.dice.nextInt(3)).setValue(CandleBlock.LIT, true));
				}
				this.keep(px, z, px + 1, z);
			}
		}
		this.scatter(13, 5.0, 23.0, 3, (dx, dz) -> {
			int under = this.tree(dx, dz, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES, 6 + this.dice.nextInt(3), 3.1);
			for (int i = 0; i < 11; i++) {
				this.lantern(dx, dz, dx + this.dice.nextInt(5) - 2, dz + this.dice.nextInt(5) - 2, under);
			}
		});
		this.low(90, Blocks.MOSS_CARPET, Blocks.FERN, Blocks.FIREFLY_BUSH, Blocks.FERN);
	}

	/** One hung from a crown, on a shorter or a longer chain. */
	private void lantern(final int dx, final int dz, final int lx, final int lz, final int under) {
		int y = under;
		while (y < under + 5 && !this.b.blocks().getOrDefault(new BlockPos(this.x + lx, y, lz), Blocks.AIR.defaultBlockState()).is(Blocks.DARK_OAK_LEAVES)) {
			y++;
		}
		int rope = this.dice.nextInt(4);
		if (y == under + 5 || lx == dx && lz == dz || y - rope - 1 <= this.g(lx, lz) + 1) {
			return;
		}
		for (int r = 1; r <= rope; r++) {
			this.set(lx, y - r, lz, Blocks.IRON_CHAIN);
		}
		this.set(lx, y - rope - 1, lz, hung());
	}

	/** A library the sea has been at, down one corner. */
	private void books() {
		int y = this.g(0, -4);
		this.keep(-8, -11, 8, 3);
		for (int dx = -7; dx <= 7; dx++) {
			for (int dz = -10; dz <= 2; dz++) {
				this.level(dx, dz, y, 8, Blocks.DIRT);
				this.set(dx, y, dz, this.dice.nextInt(4) == 0 ? Blocks.MOSS_BLOCK : (dx + dz) % 2 == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
				if (Math.abs(dx) == 7 || dz == -10) {
					int tall = Math.clamp(6 - Math.max(0, (dz + 4) / 2) - Math.max(0, dx - 2) / 2 + this.dice.nextInt(2), 1, 6);
					boolean post = (dx + 7) % 7 == 0 && (dz + 10) % 4 == 0;
					for (int up = 1; up <= tall; up++) {
						this.set(dx, y + up, dz, post ? Blocks.STRIPPED_DARK_OAK_LOG : up == 5 ? Blocks.DARK_OAK_PLANKS : Blocks.BOOKSHELF);
					}
					if (tall < 6 && !post) {
						this.set(dx, y + tall + 1, dz, Blocks.MOSS_CARPET);
					}
				}
			}
		}
		for (int dx = -4; dx <= 4; dx++) {
			if (Math.abs(dx) > 1) {
				this.up(dx, y + 1, y + 1 + this.dice.nextInt(3), -6, Blocks.BOOKSHELF);
				this.up(dx, y + 1, y + 1 + this.dice.nextInt(3), -3, Blocks.BOOKSHELF);
			}
		}
		this.set(0, y + 1, -9, facing(Furniture.of("writing_desk"), Direction.SOUTH));
		this.set(1, y + 1, -9, facing(Furniture.of("book_pile"), Direction.SOUTH));
		this.set(-1, y + 1, -9, lit("paper_lamp"));
		this.set(0, y + 1, -8, Furniture.of("bark_stool"));
		// a tree has come up through the reading room
		this.up(0, y + 1, y + 5, 0, Blocks.OAK_LOG);
		for (BlockPos at : BlockPos.betweenClosed(-3, 5, -3, 3, 8, 3)) {
			if (Math.hypot(at.getX(), at.getZ()) + Math.abs(at.getY() - 6) < 3.2) {
				this.set(at.getX(), y + at.getY(), at.getZ(), (this.dice.nextInt(3) == 0 ? Blocks.FLOWERING_AZALEA_LEAVES
					: Blocks.AZALEA_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
			}
		}
		this.scatter(5, 12.0, 22.0, 3, (dx, dz) -> this.tree(dx, dz, Blocks.OAK_LOG, Blocks.OAK_LEAVES, 5, 2.4));
		this.low(70, Blocks.SHORT_GRASS, Blocks.FERN, Blocks.LILY_OF_THE_VALLEY);
	}

	/** A bowl in the ground with a piece of the night at the bottom. */
	private void star() {
		for (int i = 0; i < 18; i++) {
			double turn = this.dice.nextDouble() * Mth.TWO_PI;
			double far = this.dice.nextDouble() * 5.5;
			int dx = Mth.floor(Math.cos(turn) * far);
			int dz = Mth.floor(Math.sin(turn) * far);
			this.set(dx, this.g(dx, dz), dz, i % 3 == 0 ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.SEA_LANTERN);
		}
		this.keep(-9, -9, 9, 9);
		this.scatter(16, 10.0, 18.0, 1, (dx, dz) -> {
			this.set(dx, this.g(dx, dz), dz, this.dice.nextInt(3) == 0 ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.AMETHYST_BLOCK);
			this.plant(dx, dz, (this.dice.nextBoolean() ? Blocks.AMETHYST_CLUSTER : Blocks.LARGE_AMETHYST_BUD).defaultBlockState());
		});
		this.scatter(5, 18.0, 25.0, 2, (dx, dz) -> this.pine(dx, dz, 7 + this.dice.nextInt(3), false));
		this.low(80, Blocks.SHORT_GRASS, Blocks.AZURE_BLUET, Blocks.SHORT_GRASS, Blocks.BLUE_ORCHID);
	}
}
