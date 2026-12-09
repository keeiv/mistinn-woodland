package life.shizune.woodland.world;

import java.util.Locale;
import java.util.Map;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Small houses, each in its own corner of the valley and after its owner's heart: for those who used to pass through,
 * once somebody has asked them to stay, and for the guests who had none. Nobody else's things are moved for one: where somebody has built, it makes do
 * with the ground.
 */
public enum Nook {
	/** A stall of its own, with a nest on the roof. */
	POCKET(Zone.ORCHARD, 15, 65, 45, Rotation.CLOCKWISE_90),
	/** A hut of wool. */
	SKEIN(Zone.MEADOW, -46, 65, 36, Rotation.CLOCKWISE_180),
	/** A mound with a telescope on it. */
	TALLY(Zone.PINEWOOD, -33, 65, -58, Rotation.NONE),
	/** A chest of drawers, rather large. */
	DRAWER(Zone.STREAM, 63, 67, -1, Rotation.CLOCKWISE_90),
	/** The six after this belong to guests. */
	BURR(Zone.CLEARING, -25, 65, 6, Rotation.COUNTERCLOCKWISE_90),
	LONGREED(Zone.STREAM, 47, 66, 19, Rotation.CLOCKWISE_90),
	KETTLE(Zone.MEADOW, -20, 66, 33, Rotation.CLOCKWISE_180),
	FROND(Zone.MEADOW, -63, 65, 22, Rotation.COUNTERCLOCKWISE_90),
	PATTER(Zone.ORCHARD, -9, 65, 71, Rotation.COUNTERCLOCKWISE_90),
	HARMONY(Zone.PINEWOOD, -2, 66, -42, Rotation.NONE);

	private static final int HIGH = 7;
	private static final int HALF = 3;
	private static final int YARD = 5;
	/** How often it looks whether the ground has been cleared. */
	private static final int AGAIN = 1200;

	/** The part of the valley it is in. */
	public final Zone zone;
	private final BlockPos floor;
	private final Rotation turned;
	public final Site site;

	Nook(final Zone zone, final int x, final int y, final int z, final Rotation turned) {
		this.zone = zone;
		this.floor = new BlockPos(x, y, z);
		this.turned = turned;
		this.site = new Site("nook_" + this.name().toLowerCase(Locale.ROOT), this::plan, code -> Map.of(), this.at(2, 1, 4), this.floor);
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 7 && Renewal.valley(server)) {
				boolean again = server.getTickCount() % AGAIN == 7;
				for (Nook nook : values()) {
					// somebody's things may have been in the way on the day it was asked
					if (again && nook.waits(Valley.of(server))) {
						nook.settle(server.overworld());
					}
					nook.site.work(server.overworld());
				}
			}
		});
	}

	private boolean waits(final Ledger valley) {
		return valley.has("settled/" + this.name().toLowerCase(Locale.ROOT)) && valley.count(this.site.wanted()) == 0;
	}

	/** Where whoever lives here stands: before the door. */
	public BlockPos door() {
		return this.at(0, 1, 3);
	}

	/** Has it built, unless somebody has set something down there. */
	public void settle(final ServerLevel level) {
		if (this.plan(1).keySet().stream().noneMatch(pos -> Keepsafe.placed(level, pos))) {
			Valley.change(level.getServer(), l -> l.with(this.site.wanted(), 1));
		}
	}

	/** Where it sleeps, if it is a guest's. */
	public BlockPos bed() {
		return this.at(0, 1, this == LONGREED ? 0 : -1);
	}

	BlockPos at(final int x, final int up, final int z) {
		return this.floor.offset(new BlockPos(x, up, z).rotate(this.turned));
	}

	private Map<BlockPos, BlockState> plan(final int stage) {
		Blueprint b = new Blueprint();
		if (stage > 0) {
			if (this != LONGREED) {
				b.plot(this.floor.getX() - HALF, this.floor.getZ() - HALF, this.floor.getX() + HALF, this.floor.getZ() + HALF, this.floor.getY(), HIGH);
			}
			this.yard(b);
			switch (this) {
				case POCKET -> this.stall(b);
				case SKEIN -> this.hut(b);
				case TALLY -> this.mound(b);
				case DRAWER -> this.drawers(b);
				case BURR -> Cabins.burr(this, b);
				case LONGREED -> Cabins.stilts(this, b);
				case KETTLE -> Cabins.teapot(this, b);
				case FROND -> Cabins.flowerpot(this, b);
				case PATTER -> Cabins.leafUmbrella(this, b);
				case HARMONY -> Cabins.bell(this, b);
			}
		}
		return b.blocks();
	}

	/** No trunk stands close round the house or before the door. The ground there is left as it is. */
	private void yard(final Blueprint b) {
		for (int x = -YARD; x <= YARD; x++) {
			for (int z = -YARD; z <= YARD + 1; z++) {
				BlockPos pos = this.at(x, 3, z);
				if (Math.max(Math.abs(x), Math.abs(z)) > HALF && pos.getY() > ValleyShape.ground(pos.getX(), pos.getZ())) {
					b.set(pos.getX(), pos.getY(), pos.getZ(), Blocks.AIR);
				}
			}
		}
	}

	/** One block, as seen from in front of the house. */
	void put(final Blueprint b, final int x, final int up, final int z, final BlockState state) {
		BlockPos pos = this.at(x, up, z);
		b.set(pos.getX(), pos.getY(), pos.getZ(), state.rotate(this.turned));
	}

	void put(final Blueprint b, final int x, final int up, final int z, final Block block) {
		this.put(b, x, up, z, block.defaultBlockState());
	}

	/** A piece of furniture with its front to the visitor. */
	void thing(final Blueprint b, final int x, final int up, final int z, final String id) {
		BlockPos pos = this.at(x, up, z);
		b.set(pos.getX(), pos.getY(), pos.getZ(), Furniture.of(id).defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, this.turned.rotate(Direction.SOUTH)));
	}

	private static BlockState barrel(final Direction facing) {
		return Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, facing);
	}

	static BlockState hanging() {
		return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
	}

	private void stall(final Blueprint b) {
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 1; z++) {
				this.put(b, x, 0, z, Blocks.SPRUCE_PLANKS);
				this.put(b, x, 4, z, x % 2 == 0 ? Blocks.WOOL.cyan() : Blocks.WOOL.white());
			}
			this.put(b, x, 1, -2, Blocks.SPRUCE_PLANKS);
			this.put(b, x, 2, -2, Blocks.SPRUCE_PLANKS);
			this.put(b, x, 3, -2, Blocks.SPRUCE_FENCE);
		}
		for (int x : new int[] {-2, 2}) {
			for (int up = 1; up <= 3; up++) {
				this.put(b, x, up, 1, Blocks.SPRUCE_FENCE);
			}
		}
		for (int x = -1; x <= 1; x++) {
			for (int z = -2; z <= 0; z++) {
				if (x != 0 || z != -1) {
					this.put(b, x, 5, z, Blocks.HAY_BLOCK);
				}
			}
		}
		this.put(b, 0, 5, -1, Blocks.WOOL.brown());
		this.put(b, 0, 3, 0, hanging());
		this.put(b, -2, 1, -1, barrel(Direction.UP));
		this.put(b, -2, 2, -1, barrel(Direction.SOUTH));
		this.put(b, -2, 1, 0, barrel(Direction.EAST));
		this.thing(b, 2, 1, -1, "coat_rack");
		this.thing(b, 1, 1, -1, "picnic_basket");
		this.thing(b, 0, 1, -1, "toy_boat");
		this.thing(b, 3, 1, 2, "umbrella_stand");
	}

	private void hut(final Blueprint b) {
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				boolean corner = Math.abs(x) == 2 && Math.abs(z) == 2;
				boolean wall = Math.abs(x) == 2 || Math.abs(z) == 2;
				this.put(b, x, 0, z, corner ? Blocks.GRASS_BLOCK : Blocks.BIRCH_PLANKS);
				if (wall && !corner) {
					this.put(b, x, 1, z, Blocks.WOOL.white());
					this.put(b, x, 2, z, Blocks.WOOL.white());
				}
				if (!corner) {
					this.put(b, x, 3, z, wall ? Blocks.WOOL.pink() : Blocks.AIR);
				}
				if (!wall) {
					this.put(b, x, 4, z, x == 0 || z == 0 ? Blocks.WOOL.white() : Blocks.WOOL.pink());
				}
			}
		}
		this.put(b, 0, 5, 0, Blocks.WOOL.pink());
		this.put(b, 0, 1, 2, Blocks.AIR);
		this.put(b, 0, 2, 2, Blocks.AIR);
		this.put(b, -2, 2, 0, Blocks.GLASS);
		this.put(b, 2, 2, 0, Blocks.GLASS);
		this.put(b, 0, 3, 0, hanging());
		this.put(b, 0, 1, -1, Blocks.LOOM.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
		this.thing(b, -1, 1, -1, "moss_cushion");
		this.thing(b, 1, 1, -1, "paper_lamp");
		this.thing(b, 0, 1, 0, "rug_round");
		// wool hung out to dry
		for (int x : new int[] {-3, 3}) {
			this.put(b, x, 1, 1, Blocks.BIRCH_FENCE);
			this.put(b, x, 2, 1, Blocks.BIRCH_FENCE);
			this.put(b, x, 1, 3, Blocks.BIRCH_FENCE);
			this.put(b, x, 2, 3, Blocks.BIRCH_FENCE);
			this.put(b, x, 2, 2, x < 0 ? Blocks.WOOL.yellow() : Blocks.WOOL.lightBlue());
		}
	}

	private void mound(final Blueprint b) {
		for (int x = -HALF; x <= HALF; x++) {
			for (int z = -HALF; z <= HALF; z++) {
				for (int up = 1; up <= HALF; up++) {
					boolean room = Math.abs(x) <= 1 && Math.abs(z) <= 1 && up <= 2;
					if (Math.sqrt(x * x + z * z + up * up) < 3.4 && !room) {
						boolean covered = Math.sqrt(x * x + z * z + (up + 1) * (up + 1)) < 3.4;
						this.put(b, x, up, z, covered ? Blocks.DIRT : (x * 3 + z * 5 + up) % 4 == 0 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK);
					}
				}
			}
		}
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 2; z++) {
				this.put(b, x, 0, z, Blocks.SPRUCE_PLANKS);
			}
			this.put(b, x, 3, 2, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
		}
		for (int up = 1; up <= 2; up++) {
			for (int x = -1; x <= 1; x++) {
				this.put(b, x, up, 3, Blocks.AIR);
			}
			this.put(b, 0, up, 2, Blocks.AIR);
			this.put(b, -1, up, 2, Blocks.STRIPPED_SPRUCE_LOG);
			this.put(b, 1, up, 2, Blocks.STRIPPED_SPRUCE_LOG);
		}
		this.thing(b, 0, 4, 0, "telescope");
		this.thing(b, -1, 1, -1, "star_globe");
		this.thing(b, 1, 1, -1, "star_lamp");
		this.thing(b, 0, 1, -1, "book_pile");
		this.thing(b, 2, 1, 3, "mushroom_lamp");
	}

	private void drawers(final Blueprint b) {
		for (int x = -2; x <= 2; x++) {
			for (int up = 1; up <= 4; up++) {
				boolean side = Math.abs(x) == 2;
				this.put(b, x, up, -2, Blocks.DARK_OAK_PLANKS);
				this.put(b, x, up, -1, side ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : up == 4 ? barrel(Direction.SOUTH) : Blocks.AIR.defaultBlockState());
				this.put(b, x, up, 0, side ? Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState() : barrel(Direction.SOUTH));
			}
			for (int z = -2; z <= 0; z++) {
				this.put(b, x, 0, z, Blocks.DARK_OAK_PLANKS);
				this.put(b, x, 5, z, Blocks.DARK_OAK_SLAB);
			}
		}
		// one drawer is the door, two have been left open
		this.put(b, 0, 1, 0, Blocks.AIR);
		this.put(b, 0, 2, 0, Blocks.AIR);
		this.put(b, 1, 1, 1, barrel(Direction.UP));
		this.put(b, -1, 3, 1, barrel(Direction.UP));
		this.put(b, 0, 3, -1, hanging());
		this.thing(b, 1, 1, -1, "indigo_cushion");
		this.thing(b, -1, 1, -1, "found_shelf");
		this.thing(b, 2, 1, 2, "shell_lamp");
		this.thing(b, -2, 1, 2, "clay_vase");
	}
}
