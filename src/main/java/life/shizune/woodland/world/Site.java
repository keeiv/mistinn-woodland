package life.shizune.woodland.world;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import life.shizune.woodland.state.Valley;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A building that grows. Every form of it is a whole plan behind a number; going from one to the next writes only what
 * differs, so what people keep inside stays as they left it. Whatever of theirs stands in the way is put in a chest by
 * the door. The work is done while nobody is close by: they come back and it is there.
 */
public final class Site {
	/** How close somebody may be while it is worked on. */
	private static final double AWAY = 20.0;
	/** Seconds of knocking before a piece of work is done. */
	private static final int WORK = 30;
	/** How far a tree that has to go may spread from its trunk. */
	private static final int BOUGH = 4;
	private static final int CROWN = 4;
	private static final int NATURE = 400;

	private final String id;
	private final IntFunction<Map<BlockPos, BlockState>> plan;
	private final IntFunction<Map<BlockPos, BlockState>> fittings;
	private final BlockPos crate;
	private final BlockPos middle;
	private int worked;

	Site(final String id, final IntFunction<Map<BlockPos, BlockState>> plan, final IntFunction<Map<BlockPos, BlockState>> fittings, final BlockPos crate, final BlockPos middle) {
		this.id = id;
		this.plan = plan;
		this.fittings = fittings;
		this.crate = crate;
		this.middle = middle;
	}

	public BlockPos middle() {
		return this.middle;
	}

	/** Where the valley keeps the form that has been asked for. */
	public String wanted() {
		return this.id + "/want";
	}

	/** Where it keeps the form that stands there. */
	public String built() {
		return this.id + "/built";
	}

	/** Called once a second. */
	void work(final ServerLevel level) {
		int built = Valley.of(level).count(this.built());
		int wanted = Valley.of(level).count(this.wanted());
		if (built == wanted || !level.isPositionEntityTicking(this.middle)) {
			this.worked = 0;
			return;
		}
		this.worked++;
		if (this.worked % 3 == 0) {
			level.playSound(null, this.middle, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 2.0F, 0.8F + 0.1F * (this.worked % 4));
		}
		if (this.worked >= WORK && level.players().stream().noneMatch(p -> !p.isSpectator() && p.position().distanceTo(Vec3.atCenterOf(this.middle)) < AWAY)) {
			this.rebuild(level, built, wanted);
			level.getServer().getPlayerList().getPlayers().forEach(p -> p.sendSystemMessage(Component.translatable("message.woodland.built." + this.id), true));
		}
	}

	/** Goes from one form to another at once. */
	public void rebuild(final ServerLevel level, final int from, final int to) {
		this.worked = 0;
		Map<BlockPos, BlockState> old = this.plan.apply(from);
		Map<BlockPos, BlockState> now = this.plan.apply(to);
		List<BlockPos> changed = new ArrayList<>();
		now.forEach((pos, state) -> {
			if (!state.equals(old.get(pos))) {
				changed.add(pos);
			}
		});
		old.keySet().stream().filter(pos -> !now.containsKey(pos) && pos.getY() > ValleyShape.ground(pos.getX(), pos.getZ())).forEach(changed::add);
		changed.forEach(pos -> fell(level, pos));
		changed.forEach(pos -> save(level, pos));
		AABB room = new AABB(this.middle);
		for (BlockPos pos : changed) {
			BlockState state = now.getOrDefault(pos, Blocks.AIR.defaultBlockState());
			level.setBlock(pos, state.isAir() ? Blocks.AIR.defaultBlockState() : state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			room = room.minmax(new AABB(pos));
		}
		this.settle(level, changed);
		this.fittings.apply(to).forEach((pos, state) -> {
			if (from != to && level.getBlockState(pos).isAir() && this.fittings.apply(from).get(pos) != state) {
				level.setBlock(pos, state, Block.UPDATE_ALL);
				Keepsafe.mark(level, pos, true);
			}
		});
		this.pack(level, room.inflate(1.5));
		Valley.change(level.getServer(), l -> l.with(this.built(), to));
	}

	/** Lets fences, panes and stairs join up, and takes down what has lost its hold. */
	private void settle(final ServerLevel level, final List<BlockPos> changed) {
		Set<BlockPos> touched = new HashSet<>();
		for (BlockPos pos : changed) {
			touched.add(pos);
			for (Direction side : Direction.values()) {
				touched.add(pos.relative(side));
			}
		}
		for (BlockPos pos : touched) {
			BlockState state = level.getBlockState(pos);
			BlockState joined = Block.updateFromNeighbourShapes(state, level, pos);
			if (joined != state) {
				if (joined.isAir()) {
					save(level, pos);
				}
				level.setBlock(pos, joined, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
	}

	/** Anything set down by hand drops as itself, with what was in it. */
	private static void save(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || !Keepsafe.placed(level, pos)) {
			return;
		}
		BlockPos other = half(state, pos);
		BlockEntity entity = level.getBlockEntity(pos);
		Block.dropResources(state, level, pos, entity);
		if (entity instanceof Container container) {
			Containers.dropContents(level, pos, container);
			container.clearContent();
		}
		Keepsafe.mark(level, pos, false);
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		if (other != null && level.getBlockState(other).is(state.getBlock())) {
			Block.dropResources(level.getBlockState(other), level, other, level.getBlockEntity(other));
			Keepsafe.mark(level, other, false);
			level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	/** Where the rest of a bed, a door or a tall flower is. */
	private static @org.jspecify.annotations.Nullable BlockPos half(final BlockState state, final BlockPos pos) {
		if (state.getBlock() instanceof BedBlock) {
			Direction facing = state.getValue(BedBlock.FACING);
			return pos.relative(state.getValue(BedBlock.PART) == BedPart.FOOT ? facing : facing.getOpposite());
		}
		if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
			return state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
		}
		return null;
	}

	private static boolean wild(final BlockState state) {
		return state.is(Blocks.OAK_LOG) || state.is(Blocks.BIRCH_LOG) || state.is(Blocks.SPRUCE_LOG) || state.is(Blocks.CHERRY_LOG);
	}

	private static boolean crown(final BlockState state) {
		return state.is(Blocks.OAK_LEAVES) || state.is(Blocks.BIRCH_LEAVES) || state.is(Blocks.SPRUCE_LEAVES) || state.is(Blocks.CHERRY_LEAVES);
	}

	private static Iterable<BlockPos> around(final BlockPos pos) {
		return BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1));
	}

	/** A tree whose trunk stands in the way goes whole, so that no crown is left hanging; its neighbours keep theirs. */
	private static void fell(final ServerLevel level, final BlockPos trunk) {
		if (!wild(level.getBlockState(trunk)) || Keepsafe.placed(level, trunk)) {
			return;
		}
		Deque<BlockPos> next = new ArrayDeque<>(List.of(trunk));
		Set<BlockPos> tree = new HashSet<>(next);
		while (!next.isEmpty() && tree.size() < NATURE) {
			for (BlockPos near : around(next.remove())) {
				if (wild(level.getBlockState(near)) && reaches(trunk, near) && !Keepsafe.placed(level, near) && tree.add(near.immutable())) {
					next.add(near.immutable());
				}
			}
		}
		tree.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
		Set<BlockPos> leaves = new HashSet<>();
		for (BlockPos log : tree) {
			for (BlockPos near : BlockPos.betweenClosed(log.offset(-BOUGH, -BOUGH, -BOUGH), log.offset(BOUGH, BOUGH, BOUGH))) {
				if (crown(level.getBlockState(near)) && !Keepsafe.placed(level, near)) {
					leaves.add(near.immutable());
				}
			}
		}
		// what hangs nearer to another trunk is that one's
		leaves.removeIf(leaf -> BlockPos.betweenClosedStream(leaf.offset(-BOUGH, -BOUGH, -BOUGH), leaf.offset(BOUGH, BOUGH, BOUGH))
			.anyMatch(log -> wild(level.getBlockState(log)) && tree.stream().noneMatch(own -> own.distSqr(leaf) < log.distSqr(leaf))));
		leaves.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
	}

	private static boolean reaches(final BlockPos trunk, final BlockPos near) {
		return Math.abs(near.getX() - trunk.getX()) <= CROWN && Math.abs(near.getZ() - trunk.getZ()) <= CROWN;
	}

	/** Everything that came down goes into a chest by the door; a second one on top if the first is full. */
	private void pack(final ServerLevel level, final AABB room) {
		for (HangingEntity hung : level.getEntitiesOfClass(HangingEntity.class, room)) {
			if (!hung.survives()) {
				hung.dropItem(level, null);
				hung.discard();
			}
		}
		Container chest = null;
		BlockPos at = this.crate;
		for (ItemEntity lying : level.getEntitiesOfClass(ItemEntity.class, room)) {
			ItemStack stack = lying.getItem().copy();
			while (!stack.isEmpty()) {
				if (chest == null || !fill(chest, stack)) {
					at = chest == null ? at : at.above();
					BlockEntity there = level.getBlockEntity(at);
					if (!(there instanceof Container) && !level.getBlockState(at).canBeReplaced()) {
						break;
					}
					if (!(there instanceof Container)) {
						level.setBlockAndUpdate(at, Blocks.BARREL.defaultBlockState());
						Keepsafe.mark(level, at, true);
					}
					chest = (Container) level.getBlockEntity(at);
				}
			}
			if (stack.isEmpty()) {
				lying.discard();
			} else {
				lying.setItem(stack);
				lying.setUnlimitedLifetime();
			}
		}
	}

	/** Puts as much of a stack as fits; false when some is left over. */
	private static boolean fill(final Container chest, final ItemStack stack) {
		for (int slot = 0; slot < chest.getContainerSize() && !stack.isEmpty(); slot++) {
			ItemStack there = chest.getItem(slot);
			if (there.isEmpty()) {
				chest.setItem(slot, stack.split(stack.getMaxStackSize()));
			} else if (ItemStack.isSameItemSameComponents(there, stack)) {
				int more = Math.min(stack.getCount(), there.getMaxStackSize() - there.getCount());
				there.grow(more);
				stack.shrink(more);
			}
		}
		chest.setChanged();
		return stack.isEmpty();
	}

	/** Whether what stands there is still mostly what was built, and not something people have put in its place. */
	public boolean standing(final ServerLevel level) {
		int there = 0;
		int all = 0;
		for (Map.Entry<BlockPos, BlockState> part : this.plan.apply(Valley.of(level).count(this.built())).entrySet()) {
			if (!part.getValue().isAir() && !part.getValue().is(Blocks.GRASS_BLOCK) && !part.getValue().is(Blocks.DIRT)) {
				all++;
				there += level.getBlockState(part.getKey()).is(part.getValue().getBlock()) ? 1 : 0;
			}
		}
		return there * 10 > all * 6;
	}
}
