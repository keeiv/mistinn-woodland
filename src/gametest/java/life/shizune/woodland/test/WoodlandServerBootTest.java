package life.shizune.woodland.test;

import java.util.Locale;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Talk;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.time.Season;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;

/**
 * A dedicated server with the mod on it, no client anywhere: it starts, the valley is there to be chosen as a world, and
 * the tables the story rests on add up.
 */
public final class WoodlandServerBootTest {
	private static final int[] GATES = {4, 10, 17, 24, 30};

	@GameTest(maxTicks = 100)
	public void boots(final GameTestHelper helper) {
		helper.assertTrue(BuiltInRegistries.ITEM.getKey(WoodlandItems.BELL_HEART).equals(Woodland.id("bell_heart")), "the mod's items are registered on the server");
		helper.assertTrue(helper.getLevel().registryAccess().lookupOrThrow(Registries.WORLD_PRESET)
			.get(ResourceKey.create(Registries.WORLD_PRESET, Woodland.id("valley"))).isPresent(), "the valley can be chosen as a world");
		helper.runAfterDelay(40, helper::succeed);
	}

	/** Whenever somebody starts, the words about in that season alone open every part of the valley. */
	@GameTest
	public void everySeasonIsEnough(final GameTestHelper helper) {
		for (Season season : Season.values()) {
			for (int parts = 1; parts <= GATES.length; parts++) {
				int open = parts;
				long about = Species.all().stream().filter(s -> s.zone() != null && s.zone().ordinal() < open && s.inSeason(season)).count();
				helper.assertTrue(about >= GATES[parts - 1],
					String.format(Locale.ROOT, "%s with %d parts open: %d words about, %d needed", season, open, about, GATES[parts - 1]));
			}
		}
		helper.succeed();
	}

	/** Nobody is ever left without a word: each guest has lines that need no special moment. */
	@GameTest
	public void everybodyHasSomethingToSay(final GameTestHelper helper) {
		for (GuestKind kind : GuestKind.values()) {
			helper.assertTrue(Talk.lines(kind).stream().anyMatch(line -> line.when().isEmpty()), kind + " has a line for any day");
		}
		helper.succeed();
	}
}
