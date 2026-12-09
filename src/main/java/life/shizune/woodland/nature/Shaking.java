package life.shizune.woodland.nature;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.time.Season;
import life.shizune.woodland.world.Keepsafe;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A tree shaken with both hands lets go of leaves, and now and then of something else: a branch, a small purse somebody
 * hid there long ago, once in a while a thing that was caught up in it. Each tree has its something once a day.
 */
public final class Shaking {
	/** How far up from its foot a trunk may go. */
	private static final int TALL = 14;
	/** How far from a log its tree may reach sideways, and how many logs a tree may have. */
	private static final int SPREAD = 6;
	private static final int WOOD = 160;
	/** How many trees a day give one person anything. */
	private static final int GIFTS = 10;
	/** Which trees have been shaken on which day, by where they stand. */
	private static final Map<Long, Integer> SHAKEN = new HashMap<>();
	private static final List<String> CAUGHT = List.of("kite", "acorn_stool", "mushroom_stool", "wind_chime", "fern_stand", "log_pile");

	private Shaking() {
	}

	public static void init() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty() || player.isSpectator() || !level.getBlockState(hit.getBlockPos()).is(BlockTags.LOGS)) {
				return InteractionResult.PASS;
			}
			BlockPos foot = foot(level, hit.getBlockPos());
			if (foot == null) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer shaker) {
				shake(shaker, foot);
			}
			return InteractionResult.SUCCESS;
		});
	}

	/** The foot of a tree that grew where it stands, from any of its logs; null for logs somebody set down or built with. */
	public static @Nullable BlockPos foot(final Level level, final BlockPos log) {
		List<BlockPos> wood = wood(level, log);
		BlockPos foot = wood.getFirst();
		BlockState under = level.getBlockState(foot.below());
		if (under.isAir() || under.is(BlockTags.LEAVES) || Keepsafe.placed(level, foot) || Keepsafe.placed(level, log) || crown(level, foot).isEmpty()) {
			return null;
		}
		return foot;
	}

	/** The highest log of the tree. */
	public static BlockPos top(final Level level, final BlockPos foot) {
		return wood(level, foot).getLast();
	}

	/** The leaves round the highest log. */
	public static List<BlockPos> crown(final Level level, final BlockPos foot) {
		BlockPos top = top(level, foot);
		List<BlockPos> leaves = new ArrayList<>();
		for (BlockPos near : BlockPos.betweenClosed(top.offset(-3, -3, -3), top.offset(3, 3, 3))) {
			if (level.getBlockState(near).is(BlockTags.LEAVES)) {
				leaves.add(near.immutable());
			}
		}
		return leaves;
	}

	/** Every log joined to this one, corners included, near enough to be one tree: lowest first, highest last. */
	private static List<BlockPos> wood(final Level level, final BlockPos log) {
		Deque<BlockPos> next = new ArrayDeque<>(List.of(log.immutable()));
		Set<BlockPos> seen = new HashSet<>(next);
		while (!next.isEmpty() && seen.size() < WOOD) {
			BlockPos at = next.remove();
			for (BlockPos near : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
				if (Math.abs(near.getX() - log.getX()) <= SPREAD && Math.abs(near.getZ() - log.getZ()) <= SPREAD && Math.abs(near.getY() - log.getY()) <= TALL
					&& level.getBlockState(near).is(BlockTags.LOGS) && seen.add(near.immutable())) {
					next.add(near.immutable());
				}
			}
		}
		List<BlockPos> all = new ArrayList<>(seen);
		all.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY).thenComparingDouble(p -> p.distSqr(log)));
		return all;
	}

	private static void shake(final ServerPlayer player, final BlockPos foot) {
		ServerLevel level = player.level();
		List<BlockPos> leaves = crown(level, foot);
		RandomSource random = level.getRandom();
		BlockState leaf = level.getBlockState(leaves.getFirst());
		for (int i = 0; i < 14; i++) {
			BlockPos at = leaves.get(random.nextInt(leaves.size()));
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(at)), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 2, 0.4, 0.2, 0.4, 0.0);
			if (Almanac.season(level) == Season.WINTER) {
				level.sendParticles(ParticleTypes.SNOWFLAKE, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 2, 0.4, 0.2, 0.4, 0.01);
			}
		}
		level.playSound(null, foot.above(2), leaf.getSoundType().getBreakSound(), SoundSource.BLOCKS, 0.6F, 1.3F);
		level.playSound(null, foot.above(3), leaf.getSoundType().getHitSound(), SoundSource.BLOCKS, 0.9F, 0.8F);
		Valley.change(player, l -> l.with("shook", l.count("shook") + 1));
		if (Lanterns.caughtIn(level, foot)) {
			Lanterns.fall(player, foot);
			return;
		}
		int day = Almanac.day(level);
		if (Integer.valueOf(day).equals(SHAKEN.put(foot.asLong(), day))) {
			return;
		}
		if (SHAKEN.size() > 4096) {
			SHAKEN.values().removeIf(when -> when != day);
		}
		Ledger person = Valley.of(player);
		int given = person.count("shakeday") == day + 1 ? person.count("shakes") : 0;
		if (given >= GIFTS) {
			return;
		}
		Valley.change(player, l -> l.with("shakeday", day + 1).with("shakes", given + 1));
		Random dice = new Random(foot.asLong() * 31L + day);
		int roll = dice.nextInt(100);
		if (roll < 40) {
			drop(level, player, foot, new ItemStack(WoodlandItems.BRANCH, 1 + dice.nextInt(2)));
		} else if (roll < 52) {
			int chestnuts = 10 + dice.nextInt(21);
			Valley.pay(player, chestnuts);
			level.playSound(null, foot, WoodlandSounds.CHESTNUT, SoundSource.PLAYERS, 0.8F, 1.2F);
			player.sendOverlayMessage(Component.translatable("message.woodland.shake.purse", chestnuts));
		} else if (roll < 58) {
			ItemStack thing = new ItemStack(Furniture.of(CAUGHT.get(dice.nextInt(CAUGHT.size()))));
			drop(level, player, foot, thing);
			player.sendOverlayMessage(Component.translatable("message.woodland.shake.thing", thing.getHoverName()));
		} else if (roll < 61) {
			drop(level, player, foot, new ItemStack(WoodlandItems.HATS.get("acorn_cap")));
		}
	}

	/** Lets something fall out of the crown on the side the shaker stands; it waits on the ground for as long as it takes. */
	public static void drop(final ServerLevel level, final ServerPlayer player, final BlockPos foot, final ItemStack stack) {
		Vec3 trunk = Vec3.atBottomCenterOf(foot);
		Vec3 side = player.position().subtract(trunk).multiply(1.0, 0.0, 1.0).normalize().scale(1.2);
		ItemEntity falling = new ItemEntity(level, trunk.x + side.x, top(level, foot).getY() - 0.5, trunk.z + side.z, stack, side.x * 0.05, 0.0, side.z * 0.05);
		falling.setUnlimitedLifetime();
		falling.setPickUpDelay(10);
		level.addFreshEntity(falling);
	}
}
