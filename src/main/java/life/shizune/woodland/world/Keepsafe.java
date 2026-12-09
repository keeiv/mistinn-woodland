package life.shizune.woodland.world;

import com.mojang.serialization.Codec;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Nothing in the valley can hurt anybody, and in the story nobody can hurt the valley: only what people set down
 * themselves comes up again. Which blocks those are is kept with each chunk and known to the client, so the hand
 * never starts on a block it may not take.
 */
public final class Keepsafe {
	private static final AttachmentType<List<Long>> PLACED = AttachmentRegistry.<List<Long>>builder()
		.persistent(Codec.LONG.listOf())
		.syncWith(ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()), AttachmentSyncPredicate.all())
		.buildAndRegister(Woodland.id("placed"));
	/** Tools that change the land without breaking it. */
	private static final Set<Item> LAND_TOOLS = Set.of(Items.BONE_MEAL, Items.FLINT_AND_STEEL, Items.FIRE_CHARGE, Items.BUCKET, Items.WATER_BUCKET, Items.LAVA_BUCKET);
	/** Below this nobody is anywhere any more. */
	private static final int PIT = 8;

	private Keepsafe() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Keepsafe::rules);
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
			entity instanceof Player ? source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && entity.getY() > PIT
				// the bees from the wild trees are left in peace as well
				: !(entity instanceof Animal && source.getEntity() instanceof Player hand && !hand.hasInfiniteMaterials()));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 0) {
				server.getPlayerList().getPlayers().forEach(Keepsafe::comfort);
				// it rains here, but it never thunders
				if (server.getWeatherData().isThundering()) {
					server.getWeatherData().setThundering(false);
				}
			}
		});
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> mayTake(level, pos, player));
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, entity) -> {
			if (player instanceof ServerPlayer picker && !placed(level, pos)) {
				Isles.pick(picker, state);
			}
			mark(level, pos, false);
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			Item item = player.getItemInHand(hand).getItem();
			boolean shapes = LAND_TOOLS.contains(item) || !(item instanceof BlockItem) && item.getDefaultInstance().isDamageableItem();
			return shapes && !mayTake(level, hit.getBlockPos(), player) ? InteractionResult.FAIL : InteractionResult.PASS;
		});
	}

	private static void rules(final MinecraftServer server) {
		GameRules rules = server.getGlobalGameRules();
		rules.set(GameRules.SPAWN_MOBS, false, server);
		rules.set(GameRules.SPAWN_PHANTOMS, false, server);
		rules.set(GameRules.SPAWN_WANDERING_TRADERS, false, server);
		rules.set(GameRules.SPAWN_PATROLS, false, server);
		rules.set(GameRules.MOB_GRIEFING, false, server);
		rules.set(GameRules.KEEP_INVENTORY, true, server);
		rules.set(GameRules.ALLOW_ENTERING_NETHER_USING_PORTALS, false, server);
		rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, 0, server);
		rules.set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, server);
		rules.set(GameRules.LOCATOR_BAR, false, server);
	}

	/** Fed, rested and out of any pit. */
	private static void comfort(final ServerPlayer player) {
		player.getFoodData().setFoodLevel(20);
		player.setAirSupply(player.getMaxAirSupply());
		player.clearFire();
		if (player.getHealth() < player.getMaxHealth()) {
			player.setHealth(player.getMaxHealth());
		}
		if (player.getY() < PIT && !player.isSpectator()) {
			if (Isles.here(player.level())) {
				Isles.aboard(player);
			} else {
				player.teleportTo(Places.ARRIVAL.getX() + 0.5, Places.ARRIVAL.getY(), Places.ARRIVAL.getZ() + 0.5);
			}
		}
	}

	/** Whether somebody may take this block away: anything in creative or a free world, else only what was set down by hand. */
	public static boolean mayTake(final Level level, final BlockPos pos, final Player player) {
		return player.hasInfiniteMaterials() || Valley.of(level).has(Valley.FREE) || placed(level, pos) || Isles.picks(level, pos, player);
	}

	public static boolean placed(final Level level, final BlockPos pos) {
		return level.getChunkAt(pos).getAttachedOrElse(PLACED, List.of()).contains(pos.asLong());
	}

	/** Remembers a block set down by hand, or forgets it once it is gone. */
	public static void mark(final Level level, final BlockPos pos, final boolean there) {
		if (level.isClientSide()) {
			return;
		}
		LevelChunk chunk = level.getChunkAt(pos);
		Set<Long> placed = new HashSet<>(chunk.getAttachedOrElse(PLACED, List.of()));
		if (there ? placed.add(pos.asLong()) : placed.remove(pos.asLong())) {
			chunk.setAttached(PLACED, List.copyOf(placed));
		}
	}
}
