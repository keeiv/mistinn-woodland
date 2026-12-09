package life.shizune.woodland.nature;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import life.shizune.woodland.guest.Happenings;
import life.shizune.woodland.guest.Mending;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Isle;
import life.shizune.woodland.world.IsleKind;
import life.shizune.woodland.world.Isles;
import life.shizune.woodland.world.ValleyShape;
import life.shizune.woodland.world.Zone;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What is out and about. Around everybody in the valley there are always a few insects, a few things lying in the grass
 * and a few shadows in the water: whatever belongs to that place, hour, season and weather, with the ones nobody can
 * name yet a little more often, so looking is never hopeless.
 */
public final class Nature {
	private static final int INSECTS = 7;
	private static final int LYING = 9;
	private static final int SHADOWS = 6;
	private static final int SUNK = 7;
	private static final int PATCHES = 2;
	private static final double AROUND = 40.0;

	private Nature() {
	}

	/** How much of the water round an isle stays empty. */
	private static final double SHALLOWS = 12.0;

	public static void init() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			// the grass something lies in is no reason not to reach it
			if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !level.getBlockState(hit.getBlockPos()).getCollisionShape(level, hit.getBlockPos()).isEmpty()) {
				return InteractionResult.PASS;
			}
			List<WildEntity> inside = level.getEntitiesOfClass(WildEntity.class, new AABB(hit.getBlockPos()), w -> !w.isRemoved());
			return inside.isEmpty() ? InteractionResult.PASS : inside.getFirst().interact(player, hand, hit.getLocation());
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				Calm.watch(player);
				if ((server.getTickCount() + player.getId()) % 30 == 0 && (player.level().dimension() == Level.OVERWORLD || Isles.here(player.level())) && !player.isSpectator()) {
					around(player.level(), player);
				}
			}
		});
	}

	private static void around(final ServerLevel level, final Player player) {
		AABB near = player.getBoundingBox().inflate(AROUND, 24.0, AROUND);
		List<WildEntity> wild = level.getEntitiesOfClass(WildEntity.class, near);
		long lying = wild.stream().filter(w -> w.move() == Species.Move.LIE).count();
		long sunk = wild.stream().filter(w -> w.move() == Species.Move.SUNK).count();
		// where the valley is busy today there are twice as many
		int busy = Zone.at(player.getX(), player.getZ()) == Happenings.lively(level) && !Isles.here(level) ? 2 : 1;
		if (wild.size() - lying - sunk < INSECTS * busy) {
			send(level, player, Species.Kind.INSECT);
		}
		if (lying < (long) LYING * Happenings.blown(level)) {
			if (level.getRandom().nextInt(3) == 0) {
				send(level, player, Species.Kind.FIND);
			} else {
				material(level, player);
			}
		}
		bottle(level, player, wild);
		earth(level, player, wild);
		if (sunk < SUNK && Isles.here(level)) {
			sink(level, player);
		}
		if (level.getEntitiesOfClass(ShadowEntity.class, near).size() < SHADOWS * busy) {
			for (int tries = 0; tries < 6; tries++) {
				if (send(level, player, Species.Kind.FISH)) {
					break;
				}
			}
		}
	}

	/**
	 * Those of a kind that would be in a part of the valley now, and last night's tale's visitor with them. What has no
	 * name yet comes twice as often, and in the part that is busy today three times.
	 */
	public static List<Species> about(final Level level, final Zone zone, final Species.Kind kind) {
		Ledger valley = Valley.of(level);
		int unnamed = zone == Happenings.lively(level) ? 3 : 2;
		List<Species> about = new ArrayList<>();
		int index = 0;
		for (Species species : Species.all()) {
			index++;
			boolean lent = valley.count("lent") == index && valley.count("lentday") == Almanac.day(level);
			if (species.kind() == kind && species.zone() == zone && (lent || species.about(level))) {
				about.addAll(Collections.nCopies(valley.has("name/" + species.id()) ? 1 : unnamed, species));
			}
		}
		return about;
	}

	/** Those of a kind that would be on an isle now: its own, three times over, and what drifts across from a part of the valley like it. */
	private static List<Species> adrift(final Level level, final IsleKind isle, final Species.Kind kind) {
		List<Species> about = new ArrayList<>(about(level, isle.akin, kind));
		for (Species species : Species.all()) {
			if (species.kind() == kind && species.move() != Species.Move.SUNK && species.isles().contains(isle.id()) && species.about(level)) {
				about.addAll(Collections.nCopies(3 + about.size() / 4, species));
			}
		}
		return about;
	}

	private static boolean send(final ServerLevel level, final Player player, final Species.Kind kind) {
		RandomSource random = level.getRandom();
		Vec3 spot = spot(level, player, 9.0, 30.0);
		if (spot == null) {
			return false;
		}
		List<Species> about = Isles.here(level) ? adrift(level, Isle.at(spot.x).kind(), kind) : about(level, Zone.at(spot.x, spot.z), kind);
		if (about.isEmpty()) {
			return false;
		}
		Species species = about.get(random.nextInt(about.size()));
		return place(level, species, spot);
	}

	/** Sets one down if the spot suits it: fish and skaters on water, everything else on dry land. */
	private static boolean place(final ServerLevel level, final Species species, final Vec3 spot) {
		boolean water = !level.getFluidState(BlockPos.containing(spot.x, spot.y - 0.5, spot.z)).isEmpty();
		if (species.move() == Species.Move.SWIM) {
			return water && level.addFreshEntity(ShadowEntity.of(level, species, spot.add(0.0, -0.45, 0.0)));
		}
		if (species.move() == Species.Move.SUNK || water != (species.move() == Species.Move.SKATE)) {
			return false;
		}
		double up = species.move() == Species.Move.FLUTTER ? 1.0 : species.move() == Species.Move.SKATE ? -0.1 : 0.0;
		return level.addFreshEntity(WildEntity.of(level, species, new ItemStack(WoodlandItems.SPECIES.get(species.id())), spot.add(0.0, up, 0.0)));
	}

	/** Puts one of those that live on the sea floor where it belongs: deep enough to dive for, and not too deep to find. */
	private static void sink(final ServerLevel level, final Player player) {
		Vec3 spot = spot(level, player, 5.0, 30.0);
		if (spot == null) {
			return;
		}
		Isle isle = Isle.at(spot.x);
		int floor = isle.ground(Mth.floor(spot.x), Mth.floor(spot.z));
		List<Species> about = Species.all().stream().filter(s -> s.move() == Species.Move.SUNK && s.isles().contains(isle.kind().id()) && s.about(level)).toList();
		if (ValleyShape.WATER - floor >= 3 && ValleyShape.WATER - floor <= 10 && !about.isEmpty()) {
			Species species = about.get(level.getRandom().nextInt(about.size()));
			level.addFreshEntity(WildEntity.of(level, species, new ItemStack(WoodlandItems.SPECIES.get(species.id())), new Vec3(spot.x, floor + 1.0, spot.z)));
		}
	}

	/** Loose earth: on grass or sand, a couple of patches at a time, until somebody has had their share of the day. */
	private static void earth(final ServerLevel level, final Player player, final List<WildEntity> near) {
		if (!Mending.more(player) || level.getRandom().nextInt(5) > 0 || near.stream().filter(w -> w.item().is(WoodlandItems.LOOSE_EARTH)).count() >= PATCHES) {
			return;
		}
		Vec3 spot = spot(level, player, 8.0, 30.0);
		if (spot != null && level.getBlockState(BlockPos.containing(spot)).canBeReplaced() && (level.getBlockState(BlockPos.containing(spot).below()).is(BlockTags.SUBSTRATE_OVERWORLD)
			|| level.getBlockState(BlockPos.containing(spot).below()).is(BlockTags.SAND))) {
			level.addFreshEntity(WildEntity.material(level, new ItemStack(WoodlandItems.LOOSE_EARTH), spot));
		}
	}

	/** Once a day the water brings everybody a bottle, somewhere along a bank. */
	private static void bottle(final ServerLevel level, final Player player, final List<WildEntity> near) {
		if (Valley.of(player).count("bottleday") == Almanac.day(level) + 1 || near.stream().anyMatch(w -> w.item().is(WoodlandItems.DRIFT_BOTTLE))) {
			return;
		}
		Vec3 spot = spot(level, player, 9.0, 34.0);
		if (spot != null && level.getFluidState(BlockPos.containing(spot.x, spot.y - 0.5, spot.z)).isEmpty()
			&& BlockPos.betweenClosedStream(BlockPos.containing(spot).offset(-2, -2, -2), BlockPos.containing(spot).offset(2, -1, 2)).anyMatch(p -> !level.getFluidState(p).isEmpty())) {
			level.addFreshEntity(WildEntity.material(level, new ItemStack(WoodlandItems.DRIFT_BOTTLE), spot));
		}
	}

	private static void material(final ServerLevel level, final Player player) {
		Vec3 spot = spot(level, player, 9.0, 30.0);
		if (spot == null || !level.getFluidState(BlockPos.containing(spot.x, spot.y - 0.5, spot.z)).isEmpty()) {
			return;
		}
		if (level.isRainingAt(BlockPos.containing(spot)) && level.getRandom().nextInt(10) == 0) {
			level.addFreshEntity(WildEntity.material(level, new ItemStack(Furniture.of("hum_seed")), spot));
			return;
		}
		if (Isles.here(level) && level.getRandom().nextInt(4) > 0) {
			boolean stalks = Isle.at(spot.x).kind() == IsleKind.BAMBOO && level.getRandom().nextInt(3) > 0;
			level.addFreshEntity(WildEntity.material(level, new ItemStack(stalks ? WoodlandItems.ISLE_BAMBOO : level.getRandom().nextBoolean() ? WoodlandItems.SEA_GLASS
				: WoodlandItems.DRIFTWOOD), spot));
			return;
		}
		// reeds and clay near water, branches and pebbles anywhere
		boolean bank = Math.abs(spot.y - ValleyShape.WATER - 1.0) < 1.6 && ValleyShape.streamDistance(spot.x, spot.z) < 14.0 || level.getRandom().nextInt(4) == 0;
		int which = level.getRandom().nextInt(2) + (bank ? 2 : 0);
		level.addFreshEntity(WildEntity.material(level, new ItemStack(WoodlandItems.MATERIALS.get(which)), spot));
	}

	/** Open ground or water at some distance from somebody, where the bell is heard. */
	static @org.jspecify.annotations.Nullable Vec3 spot(final ServerLevel level, final Player player, final double least, final double most) {
		RandomSource random = level.getRandom();
		double turn = random.nextDouble() * Mth.TWO_PI;
		double far = Mth.lerp(random.nextDouble(), least, most);
		double x = player.getX() + Math.cos(turn) * far;
		double z = player.getZ() + Math.sin(turn) * far;
		boolean isle = Isles.here(level);
		double outside = isle ? Isle.at(x).outside(x, z) + SHALLOWS : Zone.outside(x, z, Valley.parts(Valley.of(level)));
		if (outside > -1.0 || !level.isLoaded(BlockPos.containing(x, player.getY(), z))) {
			return null;
		}
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
		// not on roofs and not up the rocks
		return y > (isle ? Isle.at(x).surface(Mth.floor(x), Mth.floor(z)) : ValleyShape.surface(Mth.floor(x), Mth.floor(z))) + 2 ? null : new Vec3(Mth.floor(x) + 0.5, y, Mth.floor(z) + 0.5);
	}

	/** Their word is back: several come out at once near whoever wrote it down. */
	static void welcome(final ServerLevel level, final Species species, final ItemStack stack, final Player writer, final int many) {
		int sent = 0;
		for (int tries = 0; tries < 60 && sent < many; tries++) {
			Vec3 spot = spot(level, writer, 3.0, species.move() == Species.Move.SWIM || species.move() == Species.Move.SKATE ? 48.0 : 10.0);
			if (spot != null && place(level, species, spot)) {
				sent++;
			}
		}
		// the one that was written down is let go at the desk itself
		if (species.kind() == Species.Kind.INSECT) {
			level.addFreshEntity(WildEntity.of(level, species, stack, writer.position().add(0.0, 1.6, 0.0)));
		}
	}
}
