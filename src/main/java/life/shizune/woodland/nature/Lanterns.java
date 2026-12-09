package life.shizune.woodland.nature;

import com.mojang.math.Transformation;
import java.util.List;
import java.util.Random;
import life.shizune.woodland.home.LampBlock;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Renewal;
import life.shizune.woodland.world.Zone;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Brightness;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Some evenings a paper lantern drifts in over the fog from somewhere else and catches in a tree. It waits there,
 * lit, until somebody shakes that tree, however long that is; then it comes down with a present in it.
 */
public final class Lanterns {
	private static final String STATE = "lantern";
	private static final String DAY = "lantern/day";
	public static final String X = "lantern/x";
	private static final String Y = "lantern/y";
	public static final String Z = "lantern/z";
	/** Nothing in the air, one on its way, or one in a tree. */
	private static final int NONE = 0;
	private static final int COMING = 1;
	public static final int CAUGHT = 2;
	/** How long it takes to drift in, in ticks. */
	private static final int FLIGHT = 420;
	private static final String TAG = "woodland_lantern";
	private static final int NOTES = 10;

	private static Display.@Nullable BlockDisplay shown;
	private static int flown;
	private static Vec3 from = Vec3.ZERO;
	private static Vec3 to = Vec3.ZERO;
	private static BlockPos tree = BlockPos.ZERO;

	private Lanterns() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (!Renewal.valley(server)) {
				return;
			}
			if (flown > 0) {
				fly(server.overworld());
			} else if (server.getTickCount() % 20 == 0) {
				look(server.overworld());
			}
		});
		// one still in the air would be saved where it hangs and never looked for again
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			if (flown > 0 && shown != null) {
				shown.discard();
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			shown = null;
			flown = 0;
		});
	}

	/** Whether a lantern is waiting in the tree with this foot. */
	public static boolean caughtIn(final Level level, final BlockPos foot) {
		Ledger valley = Valley.of(level);
		return valley.count(STATE) == CAUGHT && valley.count(X) == foot.getX() && valley.count(Z) == foot.getZ() && valley.count(Y) == foot.getY();
	}

	private static void look(final ServerLevel level) {
		Ledger valley = Valley.of(level);
		if (!valley.has(Valley.RUNG)) {
			return;
		}
		int day = Almanac.day(level);
		if (valley.count(DAY) != day + 1) {
			boolean comes = valley.count(STATE) == NONE && new Random(day * 7919L + 3).nextInt(3) == 0;
			Valley.change(level.getServer(), l -> l.with(DAY, day + 1).with(STATE, comes ? COMING : l.count(STATE)));
		}
		int state = Valley.of(level).count(STATE);
		double hour = Almanac.hour(level);
		if (state == COMING && hour >= 16.5 && hour < 21.0) {
			level.players().stream().filter(p -> !p.isSpectator() && level.canSeeSky(p.blockPosition())).findFirst().ifPresent(p -> send(level, p));
		} else if (state == CAUGHT) {
			keep(level);
		}
	}

	/** Sends one in towards a tree somewhere round somebody; returns whether there was a tree to go to. */
	public static boolean send(final ServerLevel level, final ServerPlayer near) {
		BlockPos foot = pick(level, near);
		if (foot == null) {
			return false;
		}
		tree = foot;
		to = crown(level, foot);
		level.getEntities(EntityTypes.BLOCK_DISPLAY, d -> d.entityTags().contains(TAG)).forEach(Entity::discard);
		double away = level.getRandom().nextDouble() * Math.PI * 2.0;
		from = to.add(Math.cos(away) * 44.0, 20.0, Math.sin(away) * 44.0);
		shown = show(level, from);
		flown = 1;
		Valley.change(level.getServer(), l -> l.with(STATE, COMING));
		return true;
	}

	private static @Nullable BlockPos pick(final ServerLevel level, final ServerPlayer near) {
		RandomSource random = level.getRandom();
		int parts = Valley.parts(Valley.of(level));
		for (int tries = 0; tries < 200; tries++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double far = 14.0 + random.nextDouble() * 30.0;
			BlockPos foot = tree(level, parts, Mth.floor(near.getX() + Math.cos(angle) * far), Mth.floor(near.getZ() + Math.sin(angle) * far));
			if (foot != null) {
				return foot;
			}
		}
		// failing chance, every column in turn, nearest rings first
		for (int far = 12; far <= 48; far += 2) {
			for (int step = 0; step < far * 3; step++) {
				double angle = step * Math.PI * 2.0 / (far * 3);
				BlockPos foot = tree(level, parts, Mth.floor(near.getX() + Math.cos(angle) * far), Mth.floor(near.getZ() + Math.sin(angle) * far));
				if (foot != null) {
					return foot;
				}
			}
		}
		return null;
	}

	/** The foot of a grown tree whose crown covers a column inside the bell's reach, if there is one. */
	private static @Nullable BlockPos tree(final ServerLevel level, final int parts, final int x, final int z) {
		BlockPos column = new BlockPos(x, 0, z);
		if (Zone.outside(x, z, parts) > -4.0 || !level.isLoaded(column)) {
			return null;
		}
		BlockPos high = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column).below();
		// down through the crown, and the air under its edges, to the trunk if there is one
		for (int down = 0; down < 12 && (level.getBlockState(high).is(BlockTags.LEAVES) || level.getBlockState(high).isAir()); down++) {
			high = high.below();
		}
		return level.getBlockState(high).is(BlockTags.LOGS) ? Shaking.foot(level, high) : null;
	}

	/**
	 * Where in a tree it rests: caught against the side of the crown, as low as the leaves go, in a gap with open air
	 * under it, so that it can be seen from the ground; on top of the crown only when no side of it is open.
	 */
	private static Vec3 crown(final Level level, final BlockPos foot) {
		BlockPos best = null;
		for (BlockPos leaf : Shaking.crown(level, foot)) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos gap = leaf.relative(side);
				if (hangs(level, gap) && (best == null || gap.getY() < best.getY())) {
					best = gap;
				}
			}
		}
		if (best != null) {
			return Vec3.atBottomCenterOf(best).add(0.0, -0.4, 0.0);
		}
		BlockPos over = Shaking.top(level, foot);
		for (int up = 0; up < 6 && !level.getBlockState(over.above()).isAir(); up++) {
			over = over.above();
		}
		return Vec3.atBottomCenterOf(over).add(0.6, 0.9, 0.3);
	}

	/** Whether a lantern can hang in this gap and be seen from below: air there and for a few blocks under it. */
	private static boolean hangs(final Level level, final BlockPos gap) {
		for (int down = 0; down < 4; down++) {
			if (!level.getBlockState(gap.below(down)).isAir()) {
				return false;
			}
		}
		return true;
	}

	private static Display.BlockDisplay show(final ServerLevel level, final Vec3 at) {
		Display.BlockDisplay lamp = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
		lamp.setBlockState(Furniture.of("paper_lamp").defaultBlockState().setValue(LampBlock.LIT, true));
		lamp.setTransformation(new Transformation(new Vector3f(-0.8F, 0.0F, -0.8F), null, new Vector3f(1.6F, 1.6F, 1.6F), null));
		lamp.setBrightnessOverride(new Brightness(15, 15));
		lamp.setViewRange(2.0F);
		lamp.addTag(TAG);
		lamp.setPos(at);
		level.addFreshEntity(lamp);
		return lamp;
	}

	private static void fly(final ServerLevel level) {
		flown++;
		if (shown == null || shown.isRemoved()) {
			flown = 0;
			return;
		}
		double t = Math.min(1.0, (double) flown / FLIGHT);
		double eased = t * t * (3.0 - 2.0 * t);
		Vec3 at = from.lerp(to, eased).add(Math.sin(flown * 0.05) * 1.5 * (1.0 - t), Math.sin(flown * 0.08) * 0.6 * (1.0 - t), 0.0);
		if (flown % 5 == 0 || t >= 1.0) {
			shown.setPosRotInterpolationDuration(5);
			shown.teleportTo(at.x, at.y, at.z);
		}
		if (t >= 1.0) {
			flown = 0;
			Valley.change(level.getServer(), l -> l.with(STATE, CAUGHT).with(X, tree.getX()).with(Y, tree.getY()).with(Z, tree.getZ()));
			level.players().stream().filter(p -> p.distanceToSqr(at) < 64.0 * 64.0)
				.forEach(p -> p.sendOverlayMessage(Component.translatable("message.woodland.lantern.caught")));
		}
	}

	/** Keeps the one that waits lit where it is, and only the one; if its tree is gone it sets off again another evening. */
	private static void keep(final ServerLevel level) {
		Ledger valley = Valley.of(level);
		BlockPos foot = new BlockPos(valley.count(X), valley.count(Y), valley.count(Z));
		if (!level.isLoaded(foot) || level.players().stream().noneMatch(p -> p.blockPosition().closerThan(foot, 96.0))) {
			return;
		}
		if (!level.getBlockState(foot).is(BlockTags.LOGS)) {
			if (shown != null) {
				shown.discard();
				shown = null;
			}
			Valley.change(level.getServer(), l -> l.with(STATE, COMING));
			return;
		}
		Vec3 at = crown(level, foot);
		List<Display.BlockDisplay> there = level.getEntities(EntityTypes.BLOCK_DISPLAY, new AABB(foot).inflate(8.0, 24.0, 8.0), d -> d.entityTags().contains(TAG));
		if (shown == null || shown.isRemoved()) {
			shown = there.isEmpty() ? show(level, at) : there.getFirst();
		}
		there.stream().filter(d -> d != shown).forEach(Entity::discard);
	}

	/** The tree it waits in is shaken: it comes down, and there is a present in it, and a note. */
	static void fall(final ServerPlayer player, final BlockPos foot) {
		ServerLevel level = player.level();
		if (shown != null) {
			level.sendParticles(ParticleTypes.END_ROD, shown.getX(), shown.getY() + 0.5, shown.getZ(), 12, 0.3, 0.3, 0.3, 0.02);
			shown.discard();
			shown = null;
		}
		level.getEntities(EntityTypes.BLOCK_DISPLAY, new AABB(foot).inflate(8.0, 24.0, 8.0), d -> d.entityTags().contains(TAG)).forEach(Entity::discard);
		Valley.change(level.getServer(), l -> l.with(STATE, NONE));
		Valley.change(player, l -> l.with("lanterns", l.count("lanterns") + 1));
		Shaking.drop(level, player, foot, new ItemStack(Furniture.of("paper_lamp")));
		Shaking.drop(level, player, foot, new ItemStack(WoodlandItems.PRESENT));
		level.playSound(null, foot.above(2), WoodlandSounds.PAGE, SoundSource.PLAYERS, 0.9F, 1.1F);
		Component note = Component.translatable("message.woodland.lantern.note" + (1 + level.getRandom().nextInt(NOTES)));
		Show.notice(player, Component.translatable("message.woodland.lantern.down", note));
	}
}
