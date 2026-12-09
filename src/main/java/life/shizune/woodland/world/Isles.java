package life.shizune.woodland.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.Story;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandBlocks;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Going out to the isles. A raft lies on the pond once enough words are back; its bell asks where to. A new isle costs
 * a few reeds for the lashings, one already seen costs nothing, and every isle stays where it is for good. Whoever is
 * there first may give it a name.
 */
public final class Isles {
	/** What a new one costs, in dry reeds. */
	public static final int REEDS = 3;
	/** How many kinds of isle somebody has seen when the raft gives them its tally. */
	private static final int TALLY = 5;
	/** Where the valley keeps how many have been found. */
	public static final String FOUND = "isles";
	private static final String NAME = "islename/";
	private static final String SEEN = "islekind/";
	/** How many plants a day somebody may take home from out there. */
	private static final int PICKS = 10;
	private static final String PICKED = "islepicks";
	private static final String BARE = "islebare/";
	private static final int MANY = 64;
	private static final int WORDS = 12;
	private static final int LONGEST = 16;
	private static final double CLOSE = 9.0;
	public static final ResourceKey<Level> ADRIFT = ResourceKey.create(Registries.DIMENSION, Woodland.id("adrift"));
	/** Where the raft lies at home. */
	private static final BlockPos RAFT = new BlockPos(17, Isle.WATER, 11);

	public static final Site SITE = new Site("landing", Isles::plan, code -> Map.of(), new BlockPos(13, ValleyShape.GROUND + 1, 6), RAFT);

	private Isles() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Valley::mirror);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 != 0 || !Renewal.valley(server)) {
				return;
			}
			Ledger valley = Valley.of(server);
			if (valley.count(SITE.wanted()) == 0 && valley.has(Valley.RUNG) && valley.many("name/") >= WORDS) {
				Valley.change(server, l -> l.with(SITE.wanted(), 1));
			}
			SITE.work(server.overworld());
			server.getPlayerList().getPlayers().stream().filter(p -> here(p.level())).forEach(Isles::watch);
		});
	}

	/** Whether a world is the sea in the fog. */
	public static boolean here(final Level level) {
		return level.dimension() == ADRIFT;
	}

	public static @Nullable ServerLevel sea(final MinecraftServer server) {
		return server.getLevel(ADRIFT);
	}

	/** What somebody called an isle; empty if nobody has. */
	public static String name(final Ledger valley, final int number) {
		String mark = NAME + number + "/";
		return valley.marks().stream().filter(m -> m.startsWith(mark)).findFirst().map(m -> m.substring(mark.length())).orElse("");
	}

	/** How an isle is spoken of: by its name, or else by what it is like. */
	public static Component called(final Ledger valley, final int number) {
		String name = name(valley, number);
		return name.isEmpty() ? Component.translatable("isle.woodland." + new Isle(number).kind().id()) : Component.literal(name);
	}

	private static Map<BlockPos, BlockState> plan(final int stage) {
		Blueprint b = new Blueprint();
		if (stage > 0) {
			for (int x = RAFT.getX() - 1; x <= RAFT.getX() + 1; x++) {
				for (int z = RAFT.getZ() - 1; z <= RAFT.getZ() + 2; z++) {
					b.set(x, RAFT.getY(), z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
				}
			}
			b.set(RAFT.getX() + 1, RAFT.getY() + 1, RAFT.getZ() + 2, WoodlandBlocks.LANDING_BELL);
		}
		return b.blocks();
	}

	/** Something asked at a raft's bell. */
	public static void answer(final ServerPlayer player, final String what, final String about) {
		Isle isle = Isle.at(player.getX());
		Vec3 raft = here(player.level()) ? isle.landing() : Vec3.atCenterOf(RAFT);
		if (player.position().distanceTo(raft) > CLOSE) {
			return;
		}
		switch (what) {
			case "islename" -> {
				String name = StringUtil.filterText(about).strip();
				if (here(player.level()) && !name.isEmpty() && name.length() <= LONGEST) {
					String mark = NAME + isle.number() + "/";
					Valley.change(player.level().getServer(), l -> {
						Ledger next = l;
						for (String old : l.marks().stream().filter(m -> m.startsWith(mark)).toList()) {
							next = next.without(old);
						}
						return next.with(mark + name);
					});
					Valley.change(player, l -> l.with("namedisle"));
					player.sendSystemMessage(Component.translatable("message.woodland.isle.named", name), true);
				}
			}
			case "sail" -> {
				if (about.equals("home")) {
					home(player);
				} else if (about.equals("new")) {
					further(player);
				} else if (about.matches("\\d{1,2}") && Integer.parseInt(about) < Valley.of(player.level()).count(FOUND)) {
					out(player, new Isle(Integer.parseInt(about)));
				}
			}
			default -> Woodland.LOGGER.warn("A raft was asked for {}", what);
		}
	}

	/** Brings somebody to the raft that is nearest: the one on the pond, or the one that took them out. */
	public static void aboard(final ServerPlayer player) {
		if (here(player.level())) {
			go(player, player.level(), Isle.at(player.getX()).landing(), 180.0F);
		} else if (player.level() == player.level().getServer().overworld() && Valley.of(player.level()).count(SITE.built()) > 0) {
			go(player, player.level(), new Vec3(RAFT.getX() + 0.5, RAFT.getY() + 1.0, RAFT.getZ() + 0.5), 180.0F);
		}
	}

	private static void home(final ServerPlayer player) {
		if (here(player.level())) {
			go(player, player.level().getServer().overworld(), new Vec3(RAFT.getX() + 0.5, RAFT.getY() + 1.0, RAFT.getZ() + 0.5), 180.0F);
		}
	}

	private static void further(final ServerPlayer player) {
		int found = Valley.of(player.level()).count(FOUND);
		if (found >= Isle.MANY) {
			player.sendSystemMessage(Component.translatable("message.woodland.isle.all"), true);
			return;
		}
		if (found > 0 && !player.hasInfiniteMaterials()) {
			if (player.getInventory().countItem(WoodlandItems.DRY_REED) < REEDS) {
				player.sendSystemMessage(Component.translatable("message.woodland.isle.reeds", REEDS), true);
				return;
			}
			player.getInventory().clearOrCountMatchingItems(s -> s.is(WoodlandItems.DRY_REED), false, REEDS, player.inventoryMenu.getCraftSlots());
		}
		Valley.change(player.level().getServer(), l -> l.with(FOUND, found + 1));
		Isle isle = new Isle(found);
		if (out(player, isle)) {
			fill(player.level(), isle);
		}
	}

	private static boolean out(final ServerPlayer player, final Isle isle) {
		ServerLevel sea = sea(player.level().getServer());
		if (sea == null) {
			Woodland.LOGGER.error("The sea in the fog is missing from this world");
			return false;
		}
		go(player, sea, isle.landing(), 180.0F);
		regrow(sea, isle);
		String kind = isle.kind().id();
		Ledger valley = Valley.of(sea);
		if (!Valley.of(player).has(SEEN + kind)) {
			Valley.change(player, l -> l.with(SEEN + kind));
			if (Valley.of(player).many(SEEN) == TALLY) {
				Story.give(player, new ItemStack(WoodlandItems.RAFT_TOKEN));
			}
			Show.to(player, Show.TALE, "", List.of(Component.translatable("tale.woodland.isle." + kind + ".1"), Component.translatable("tale.woodland.isle." + kind + ".2")));
		} else {
			player.sendSystemMessage(called(valley, isle.number()), true);
		}
		return true;
	}

	private static void go(final ServerPlayer player, final ServerLevel level, final Vec3 to, final float yaw) {
		player.stopRiding();
		Show.to(player, Show.FOG, "sail", List.of());
		player.teleportTo(level, to.x, to.y, to.z, Set.of(), yaw, 0.0F, true);
		level.playSound(null, to.x, to.y, to.z, SoundEvents.BOAT_PADDLE_WATER, SoundSource.PLAYERS, 0.8F, 0.8F);
	}

	/** Something of somebody's has washed up on every isle, once. */
	private static void fill(final ServerLevel level, final Isle isle) {
		if (level.getBlockEntity(IsleWork.crate(isle)) instanceof Container crate) {
			RandomSource dice = level.getRandom();
			List<Item> finds = new ArrayList<>(List.of(WoodlandItems.PRESENT, WoodlandItems.SEA_GLASS, WoodlandItems.DRIFTWOOD, WoodlandItems.ISLE_BAMBOO, WoodlandItems.STAR_SHARD,
				WoodlandItems.MIST_CANDY));
			finds.addAll(WoodlandItems.TEAS);
			crate.setItem(13, new ItemStack(WoodlandItems.PRESENT));
			for (int i = 0; i < 4; i++) {
				Item item = finds.get(dice.nextInt(finds.size()));
				crate.setItem(dice.nextInt(crate.getContainerSize() / 2) * 2, new ItemStack(item, item == WoodlandItems.PRESENT ? 1 : 1 + dice.nextInt(4)));
			}
		}
	}

	/** The fog turns people round here too, and the spring steams. */
	private static void watch(final ServerPlayer player) {
		Isle isle = Isle.at(player.getX());
		if (isle.outside(player.getX(), player.getZ()) > 0.0 && !player.isSpectator()) {
			Vec3 back = isle.landing();
			player.stopRiding();
			player.setDeltaMovement(Vec3.ZERO);
			player.connection.teleport(back.x, back.y, back.z, 180.0F, 0.0F);
			Show.to(player, Show.FOG, "", List.of());
		}
		if (isle.kind() == IsleKind.SPRING) {
			double reach = isle.kind().pool();
			player.level().sendParticles(ParticleTypes.CLOUD, isle.x() + 0.5, Isle.WATER + 1.1, 0.5, 5, reach * 0.4, 0.05, reach * 0.4, 0.004);
			if (player.isInWater() && Math.hypot(player.getX() - isle.x(), player.getZ()) < reach + 1.0) {
				player.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 180, 0, false, false, true));
			}
		}
	}

	/** Whether something growing on an isle may be picked: whoever rows out may bring a flower back. */
	static boolean picks(final Level level, final BlockPos pos, final Player player) {
		return here(level) && grows(level.getBlockState(pos)) && picked(player) < PICKS;
	}

	/** How many somebody has taken along today. */
	private static int picked(final Player player) {
		int count = Valley.of(player).count(PICKED);
		return count / MANY == Almanac.day(player.level()) + 1 ? count % MANY : 0;
	}

	/** Something that grew there has been taken; the isle will put it back overnight. */
	static void pick(final ServerPlayer player, final BlockState what) {
		if (!here(player.level()) || !grows(what)) {
			return;
		}
		int now = picked(player) + 1;
		Valley.change(player, l -> l.with(PICKED, (Almanac.day(player.level()) + 1) * MANY + now));
		Valley.change(player.level().getServer(), l -> l.with(BARE + Isle.at(player.getX()).number(), Almanac.day(player.level()) + 1));
		if (now == PICKS) {
			player.sendSystemMessage(Component.translatable("message.woodland.isle.hands"), true);
		}
	}

	/** Whatever was picked on an earlier day stands where it stood again. */
	private static void regrow(final ServerLevel sea, final Isle isle) {
		int bare = Valley.of(sea).count(BARE + isle.number());
		if (bare == 0 || bare == Almanac.day(sea) + 1) {
			return;
		}
		IsleWork.of(isle).blocks().forEach((pos, state) -> {
			if (grows(state) && sea.getBlockState(pos).isAir() && !sea.getBlockState(pos.below()).isAir()) {
				sea.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		});
		Valley.change(sea.getServer(), l -> l.with(BARE + isle.number(), 0));
	}

	private static boolean grows(final BlockState state) {
		Block block = state.getBlock();
		return block instanceof VegetationBlock && state.getFluidState().isEmpty() || block instanceof BambooStalkBlock || block == Blocks.PUMPKIN || block == Blocks.MELON || block == Blocks.SNOW;
	}
}
