package life.shizune.woodland.world;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Locale;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.Story;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Season;
import life.shizune.woodland.time.Turning;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * What a season lays on the ground: wild flowers in spring, fallen leaves in autumn, snow in winter. It changes from
 * where people are outwards, one chunk after another; nothing set down by hand is covered or taken away, and paths stay
 * swept. With an empty hand it can be picked up.
 */
public final class Groundcover {
	private static final AttachmentType<Integer> LIES = AttachmentRegistry.<Integer>builder().persistent(Codec.INT).buildAndRegister(Woodland.id("cover"));
	/** What each season brings, by its place in the year; summer is only green. */
	private static final List<Block> COVERS = List.of(Blocks.WILDFLOWERS, Blocks.AIR, Blocks.LEAF_LITTER, Blocks.SNOW);
	private static final int REACH = 9;
	private static final int EVERY = 4;
	private static final int AT_ONCE = 3;
	/** A lamp this bright keeps the ground round it clear of snow. */
	private static final int WARM = 10;
	/** One patch of wild flowers to so many blocks of grass, at most. */
	private static final int SELDOM = 22;

	private Groundcover() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % EVERY != 0) {
				return;
			}
			Turning.look(server.overworld());
			Season season = Turning.now();
			if (season == null) {
				return;
			}
			int left = AT_ONCE;
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				left = around(player.level(), player.chunkPosition(), season, left);
			}
			if (server.getTickCount() % 100 == 0) {
				server.getPlayerList().getPlayers().forEach(p -> tell(p, season));
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> Turning.look(null));
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			BlockState state = level.getBlockState(hit.getBlockPos());
			if (Turning.now() == null || hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty() || player.isSpectator() || !COVERS.contains(state.getBlock())) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer picker) {
				pick(picker, hit.getBlockPos(), state);
			}
			return InteractionResult.SUCCESS;
		});
	}

	private static void pick(final ServerPlayer picker, final BlockPos pos, final BlockState state) {
		ServerLevel level = picker.level();
		Keepsafe.mark(level, pos, false);
		level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		level.playSound(null, pos, state.getSoundType().getBreakSound(), SoundSource.BLOCKS, 0.7F, 1.1F);
		Story.give(picker, state.is(Blocks.SNOW) ? new ItemStack(Items.SNOWBALL, 2) : new ItemStack(state.getBlock()));
	}

	/** The first morning of a season has a line of its own. */
	private static void tell(final ServerPlayer player, final Season season) {
		int seen = Valley.of(player).count("season");
		if (seen != season.ordinal() + 1 && Valley.of(player.level()).has(Valley.RUNG)) {
			Valley.change(player, l -> l.with("season", season.ordinal() + 1));
			if (seen != 0) {
				Show.notice(player, Component.translatable("message.woodland.season." + season.name().toLowerCase(Locale.ROOT)));
			}
		}
	}

	private static int around(final ServerLevel level, final ChunkPos middle, final Season season, final int most) {
		int left = most;
		for (int ring = 0; ring <= REACH && left > 0; ring++) {
			for (int x = -ring; x <= ring && left > 0; x++) {
				for (int z = -ring; z <= ring && left > 0; z += Math.abs(x) == ring ? 1 : Math.max(1, ring * 2)) {
					LevelChunk chunk = level.getChunkSource().getChunkNow(middle.x() + x, middle.z() + z);
					if (chunk != null && chunk.getAttachedOrElse(LIES, -1) != season.ordinal() && level.shouldTickBlocksAt(chunk.getPos().pack())) {
						turn(level, chunk, season);
						left--;
					}
				}
			}
		}
		return left;
	}

	/** Takes up what the last season laid over a chunk, and lays the new one's. */
	private static void turn(final ServerLevel level, final LevelChunk chunk, final Season season) {
		chunk.setAttached(LIES, season.ordinal());
		if (Isles.here(level) && Isle.at(chunk.getPos().getMiddleBlockX()).kind() == IsleKind.FROST) {
			return;
		}
		for (int i = 0; i < 256; i++) {
			int x = chunk.getPos().getMinBlockX() + (i & 15);
			int z = chunk.getPos().getMinBlockZ() + (i >> 4);
			BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
			BlockPos ground = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			clear(level, top);
			clear(level, ground);
			int dice = (int) (Mth.getSeed(ground) >> 16 & 1023L);
			boolean shaded = ground.getY() < top.getY();
			switch (season) {
				case SPRING -> {
					// they stand together in drifts
					if (!shaded && dice % SELDOM < 1 + Math.round(2.0 * Math.sin(x * 0.19) * Math.cos(z * 0.23)) && level.getBlockState(ground.below()).is(Blocks.GRASS_BLOCK)) {
						lay(level, ground, scattered(Blocks.WILDFLOWERS, dice));
					}
				}
				case AUTUMN -> {
					if (shaded && dice % 5 < 3 && !level.getBlockState(top.below()).is(Blocks.SPRUCE_LEAVES) && level.getBlockState(ground.below()).is(BlockTags.SUBSTRATE_OVERWORLD)) {
						lay(level, ground, scattered(Blocks.LEAF_LITTER, dice));
					}
				}
				case WINTER -> {
					snow(level, top);
					// half of it comes through the leaves
					if (shaded && dice % 2 == 0) {
						snow(level, ground);
					}
				}
				default -> {
				}
			}
		}
	}

	private static BlockState scattered(final Block block, final int dice) {
		return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.from2DDataValue(dice >> 3 & 3))
			.setValue(block == Blocks.LEAF_LITTER ? BlockStateProperties.SEGMENT_AMOUNT : BlockStateProperties.FLOWER_AMOUNT, (dice >> 5 & 3) + 1);
	}

	private static void snow(final ServerLevel level, final BlockPos pos) {
		if (level.getBrightness(LightLayer.BLOCK, pos) < WARM) {
			lay(level, pos, Blocks.SNOW.defaultBlockState());
		}
	}

	private static void lay(final ServerLevel level, final BlockPos pos, final BlockState cover) {
		if (level.getBlockState(pos).isAir() && cover.canSurvive(level, pos) && !Keepsafe.placed(level, pos.below())) {
			level.setBlock(pos, cover, Block.UPDATE_CLIENTS);
		}
	}

	private static void clear(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!state.isAir() && COVERS.contains(state.getBlock()) && !Keepsafe.placed(level, pos)) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}
}
