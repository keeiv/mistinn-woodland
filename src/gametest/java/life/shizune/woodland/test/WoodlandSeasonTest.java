package life.shizune.woodland.test;

import java.util.Locale;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Season;
import life.shizune.woodland.time.Turning;
import life.shizune.woodland.world.Keepsafe;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

/** The four seasons from the same two places, and what the snow leaves alone. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandSeasonTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.command("weather clear");
			BlockPos table = new BlockPos(6, 66, 12);
			BlockPos own = new BlockPos(8, 66, 12);
			visit.on(p -> {
				Valley.change(p.level().getServer(), l -> l.with(Valley.RUNG));
				p.level().setBlockAndUpdate(table, Furniture.of("tea_table").defaultBlockState());
				p.level().setBlockAndUpdate(own.below(), Blocks.GRASS_BLOCK.defaultBlockState());
				p.level().setBlockAndUpdate(own, Blocks.SNOW.defaultBlockState());
				Keepsafe.mark(p.level(), own, true);
			});
			for (Season season : Season.values()) {
				String name = season.name().toLowerCase(Locale.ROOT);
				visit.command("time set " + ((season.ordinal() * 7 + 28) * 24000 + 5000));
				visit.stand(0.5, 66, 20.5, 180.0F, -4.0F);
				context.waitTicks(160);
				ValleyVisit.check(visit.server(p -> Turning.now()) == season, "it is " + name);
				visit.photo("season_" + name + "_fire");
				long snow = visit.server(p -> BlockPos.betweenClosedStream(-24, 62, -24, 24, 90, 24).filter(b -> p.level().getBlockState(b).is(Blocks.SNOW)).count());
				ValleyVisit.check(season == Season.WINTER ? snow > 500 : snow == 1, "snow lying in " + name + ": " + snow);
				visit.command("gamemode spectator @a");
				visit.stand(-26.5, 86, 40.5, -145.0F, 24.0F);
				context.waitTicks(40);
				visit.photo("season_" + name + "_above");
				visit.command("gamemode survival @a");
			}
			ValleyVisit.check(visit.server(p -> p.level().getBlockState(table).is(Furniture.of("tea_table"))), "what was set down stands where it stood");
			visit.command("weather thunder");
			visit.stand(0.5, 66, 20.5, 180.0F, -4.0F);
			context.waitTicks(200);
			visit.photo("season_winter_snowing");
			ValleyVisit.check(visit.server(p -> p.level().isRaining() && !p.level().isThundering()), "it snows and never thunders");
			visit.command("weather clear");
			visit.command("time set " + (36 * 24000 + 15500));
			context.waitTicks(200);
			visit.photo("season_summer_night");
			ValleyVisit.check(visit.server(p -> p.level().getBlockState(own).is(Blocks.SNOW)), "snow somebody set down is theirs");
		}
	}
}
