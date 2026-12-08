package life.shizune.woodland.world;

import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What changes in a valley after it is made: the two buildings that grow, and what later versions of the mod have added
 * to the land, which a valley from before gets the next time it is opened.
 */
public final class Renewal {
	private static final int G = ValleyShape.GROUND;

	private Renewal() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Renewal::renew);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 0 && valley(server)) {
				House.SITE.work(server.overworld());
				Store.SITE.work(server.overworld());
				Hall.want(server);
				Hall.SITE.work(server.overworld());
				if (Valley.of(server).has("work/footbath")) {
					steam(server.overworld());
				}
			}
		});
	}

	/** Whether the world is a valley at all: the mod may also be on a server whose world is another. */
	public static boolean valley(final MinecraftServer server) {
		return server.overworld().getChunkSource().getGenerator() instanceof ValleyGenerator;
	}

	/** The footbath steams, and whoever stands in it is lighter on their feet for a while. */
	private static void steam(final ServerLevel level) {
		Vec3 middle = Works.WARM.getCenter();
		if (level.getNearestPlayer(middle.x, middle.y, middle.z, 32.0, false) == null) {
			return;
		}
		level.sendParticles(ParticleTypes.CLOUD, middle.x, 66.1, middle.z, 3, 1.6, 0.05, 1.2, 0.004);
		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, Works.WARM, ServerPlayer::isInWater)) {
			if (!player.hasEffect(MobEffects.SPEED)) {
				player.sendSystemMessage(Component.translatable("message.woodland.footbath"), true);
			}
			player.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 180, 0, false, false, true));
		}
	}

	private static void renew(final MinecraftServer server) {
		if (valley(server) && !Valley.of(server).has("renewed/2")) {
			ServerLevel level = server.overworld();
			furniture(level);
			Valley.change(server, l -> l.with("renewed/2"));
		}
		if (valley(server) && !Valley.of(server).has("renewed/3")) {
			Rim.build(server.overworld());
			Valley.change(server, l -> l.with("renewed/3"));
		}
		if (valley(server) && !Valley.of(server).has("renewed/4")) {
			seams(server.overworld());
			Valley.change(server, l -> l.with("renewed/4"));
		}
	}

	/** Panes and fences at the edge of a chunk were set before their neighbours were there, and only reached half way. */
	private static void seams(final ServerLevel level) {
		Blueprint.VALLEY.blocks().forEach((pos, state) -> {
			boolean edge = (pos.getX() & 15) % 15 == 0 || (pos.getZ() & 15) % 15 == 0;
			BlockState there = edge && !state.isAir() ? level.getBlockState(pos) : state;
			if (edge && !state.isAir() && there.is(state.getBlock())) {
				BlockState joined = Block.updateFromNeighbourShapes(there, level, pos);
				if (joined != there && !joined.isAir()) {
					level.setBlock(pos, joined, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
			}
		});
	}

	/** The bed, the chest and the lamp in the first room are the traveller's own, and the lamp has a beam to hang from. */
	private static void furniture(final ServerLevel level) {
		for (int x = 14; x <= 18; x++) {
			BlockPos beam = new BlockPos(x, G + 5, -12);
			if (!Keepsafe.placed(level, beam) && (level.getBlockState(beam).isAir() || level.getBlockState(beam).is(Blocks.SPRUCE_FENCE))) {
				level.setBlock(beam, House.plan(0).get(beam), Block.UPDATE_ALL);
			}
		}
		BlockPos bed = new BlockPos(14, G + 2, -13);
		for (BlockPos pos : new BlockPos[] {bed, bed.north(), new BlockPos(18, G + 2, -14), new BlockPos(16, G + 4, -12)}) {
			if (!level.getBlockState(pos).isAir()) {
				Keepsafe.mark(level, pos, true);
			}
		}
	}
}
