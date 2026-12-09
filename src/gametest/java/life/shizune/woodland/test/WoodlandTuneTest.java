package life.shizune.woodland.test;

import java.util.List;
import java.util.stream.IntStream;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.Piece;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.ValleyShape;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The music follows the hour, the weather and the place, and the title has a piece of its own. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandTuneTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		hear(context, "music.title", "on the title screen");
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.stand(0.5, ValleyShape.GROUND + 1, 14.5, 180.0F, 0.0F);
			hour(context, visit, 0, "music.dawn");
			hour(context, visit, 5000, "music.day");
			hour(context, visit, 12000, "music.evening");
			hour(context, visit, 17000, "music.night");
			visit.command("weather rain");
			context.waitTicks(140);
			hear(context, "music.rain", "in the rain");
			visit.stand(17.5, 67.0, -10.8, 160.0F, 8.0F);
			hear(context, "music.home", "at home, rain or not");
			ValleyVisit.check(context.computeOnClient(mc -> IntStream.range(0, 200).allMatch(i -> bubbles(mc, SoundEvents.AMBIENT_UNDERWATER_LOOP_ADDITIONS_RARE, i)
				&& bubbles(mc, SoundEvents.AMBIENT_UNDERWATER_LOOP_ADDITIONS_ULTRA_RARE, i))), "nothing growls under water, there are only bubbles");
			visit.on(p -> {
				Valley.change(p, l -> l.with("piece/isle"));
				Piece.turn(p);
			});
			context.waitTicks(10);
			hear(context, "music.isle", "off the gramophone");
			visit.on(Piece::turn);
			visit.on(Piece::turn);
			context.waitTicks(10);
			ValleyVisit.check(visit.server(p -> Piece.on(Valley.of(p.level())) == null), "and off again after the last one known");
			corner(context, visit);
		}
	}

	private static void hour(final ClientGameTestContext context, final ValleyVisit visit, final int time, final String piece) {
		visit.command("time set " + time);
		context.waitTicks(30);
		hear(context, piece, "at " + time);
	}

	/** The music corner and the study, to look at. */
	private static void corner(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.command("weather clear");
		visit.command("time set 5000");
		visit.on(p -> {
			int x = 10;
			for (String id : List.of("harmonium", "reed_cello", "music_stand", "shell_gramophone", "tall_bookcase", "valley_globe", "wash_stand", "spice_shelf")) {
				BlockPos at = new BlockPos(x++, ValleyShape.GROUND + 1, 3);
				p.level().setBlockAndUpdate(at.below(), Blocks.SPRUCE_PLANKS.defaultBlockState());
				p.level().setBlockAndUpdate(at.north(), Blocks.BIRCH_PLANKS.defaultBlockState());
				p.level().setBlockAndUpdate(at.north().above(), Blocks.BIRCH_PLANKS.defaultBlockState());
				p.level().setBlockAndUpdate(at, Furniture.of(id).defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
			}
		});
		visit.stand(14.0, ValleyShape.GROUND + 1, 8.2, 180.0F, 14.0F);
		visit.photo("corner");
		visit.stand(11.7, ValleyShape.GROUND + 1, 6.0, 180.0F, 22.0F);
		visit.photo("corner_music");
		visit.stand(16.0, ValleyShape.GROUND + 1, 6.0, 180.0F, 22.0F);
		visit.photo("corner_study");
	}

	private static boolean bubbles(final Minecraft mc, final SoundEvent sound, final int dice) {
		return mc.getSoundManager().getSoundEvent(sound.location()).getSound(RandomSource.create(dice)).getLocation().getPath().contains("bubbles");
	}

	private static void hear(final ClientGameTestContext context, final String piece, final String when) {
		Music music = context.computeOnClient(Minecraft::getSituationalMusic);
		boolean there = music != null && context.computeOnClient(mc -> mc.getSoundManager().getSoundEvent(Woodland.id(piece))) != null;
		String heard = music == null ? "nothing" : music.sound().value().location().getPath();
		ValleyVisit.check(there && heard.equals(piece), piece + " " + when + " (heard " + heard + ")");
	}
}
