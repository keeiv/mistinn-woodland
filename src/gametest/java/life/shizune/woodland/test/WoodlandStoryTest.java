package life.shizune.woodland.test;

import java.util.List;
import life.shizune.woodland.block.VerdigrisBellBlock;
import life.shizune.woodland.guest.Errands;
import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.nature.FloatEntity;
import life.shizune.woodland.nature.Naming;
import life.shizune.woodland.nature.ShadowEntity;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.nature.WildEntity;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Places;
import life.shizune.woodland.world.ValleyShape;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The story from the first evening to the last, with the player's own hands where hands are needed: the heart is hung,
 * the bell rung, an insect taken on an open hand, a fish drawn in, a word written; then the valley opens part by part,
 * the eight notes are found, and the ninth answers.
 */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandStoryTest implements FabricClientGameTest {
	private static final int G = ValleyShape.GROUND;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, false)) {
			play(context, visit);
		}
	}

	static void play(final ClientGameTestContext context, final ValleyVisit visit) {
		bell(context, visit);
		insect(context, visit);
		fish(context, visit);
		desk(context, visit);
		people(context, visit);
		valleyOpens(context, visit);
		lastEvening(context, visit);
	}

	private static void use(final ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(8);
	}

	private static void hold(final ValleyVisit visit, final ItemStack stack) {
		visit.on(p -> {
			p.getInventory().setSelectedSlot(0);
			p.getInventory().setItem(0, stack);
		});
	}

	/** Faces the bell; the same spot serves for hanging the heart and for every ringing. */
	private static void atBell(final ValleyVisit visit) {
		visit.stand(0.5, G + 1, -6.3, 180.0F, -22.0F);
	}

	private static void bell(final ClientGameTestContext context, final ValleyVisit visit) {
		atBell(visit);
		visit.photo("story_1_empty_bell");
		use(context);
		ValleyVisit.check(visit.server(p -> p.level().getBlockState(Places.BELL).getValue(VerdigrisBellBlock.HEART)), "the heart hangs in the bell");
		ValleyVisit.check(visit.server(p -> !Valley.of(p.level()).has(Valley.RUNG)), "it has not rung yet");
		use(context);
		ValleyVisit.check(visit.server(p -> Valley.of(p.level()).has(Valley.RUNG)), "the bell rings");
		ValleyVisit.check(visit.server(p -> p.getInventory().countItem(WoodlandItems.REED_ROD) == 1), "a rod comes with it");
		context.waitTicks(60);
		visit.photo("story_2_rung");
	}

	private static void insect(final ClientGameTestContext context, final ValleyVisit visit) {
		hold(visit, ItemStack.EMPTY);
		visit.stand(8.5, G + 1, 4.5, 180.0F, 20.0F);
		Species white = Species.of("page_white");
		// walked up to at a stride it is gone; this one comes by itself to somebody who stands still
		visit.on(p -> p.level().addFreshEntity(WildEntity.of(p.level(), white, new ItemStack(WoodlandItems.SPECIES.get("page_white")), p.position().add(0.0, 1.2, -3.0))));
		context.waitTicks(80);
		context.waitFor(mc -> mc.crosshairPickEntity instanceof WildEntity, 400);
		visit.photo("story_3_open_hand");
		use(context);
		ValleyVisit.check(visit.server(p -> p.getInventory().countItem(WoodlandItems.SPECIES.get("page_white")) == 1), "an insect sits on an open hand");
	}

	private static void fish(final ClientGameTestContext context, final ValleyVisit visit) {
		Vec3 water = visit.server(WoodlandStoryTest::water);
		hold(visit, new ItemStack(WoodlandItems.REED_ROD));
		// held at the surface, wading, before the wait for the world to draw: how long that takes varies, and a player left
		// to sink through it may end up too deep to cast
		visit.on(p -> p.setNoGravity(true));
		visit.stand(water.x, water.y - 0.4, water.z + 6.0, 180.0F, 25.0F);
		use(context);
		context.waitTicks(40);
		ValleyVisit.check(visit.server(p -> !floats(p).isEmpty()), "the float is out");
		visit.on(p -> p.level().addFreshEntity(ShadowEntity.of(p.level(), Species.of("button_loach"), floats(p).getFirst().position().add(1.5, -0.5, 0.0))));
		for (int wait = 0; wait < 600 && !visit.server(WoodlandStoryTest::biting); wait++) {
			context.waitTick();
		}
		visit.photo("story_4_bite");
		use(context);
		visit.on(p -> p.setNoGravity(false));
		ValleyVisit.check(visit.server(p -> Species.all().stream().anyMatch(s -> s.kind() == Species.Kind.FISH && p.getInventory().countItem(WoodlandItems.SPECIES.get(s.id())) > 0)),
			"a fish is drawn in when the float goes under");
	}

	private static List<FloatEntity> floats(final ServerPlayer player) {
		return player.level().getEntitiesOfClass(FloatEntity.class, player.getBoundingBox().inflate(32.0));
	}

	private static boolean biting(final ServerPlayer player) {
		return floats(player).stream().anyMatch(f -> f.fish() != null && f.fish().biting());
	}

	/** Open water inside the clearing. */
	private static Vec3 water(final ServerPlayer player) {
		for (int x = 10; x < 34; x++) {
			for (int z = -10; z < 24; z++) {
				boolean open = true;
				for (int dz = 0; dz < 7; dz++) {
					open &= ValleyShape.ground(x, z + dz) < ValleyShape.WATER - 1;
				}
				if (open) {
					return new Vec3(x + 0.5, ValleyShape.WATER, z + 0.5);
				}
			}
		}
		throw new AssertionError("no open water in the clearing");
	}

	private static void desk(final ClientGameTestContext context, final ValleyVisit visit) {
		hold(visit, new ItemStack(WoodlandItems.SPECIES.get("page_white")));
		visit.stand(Places.DESK.getX() + 0.5, Places.DESK.getY(), Places.DESK.getZ() + 2.3, 180.0F, 25.0F);
		visit.photo("story_5_desk");
		use(context);
		ValleyVisit.check(visit.server(p -> Valley.of(p.level()).has("name/page_white")), "a word is written down");
		context.waitTicks(30);
		visit.photo("story_6_word_back");
	}

	/** Everybody who is here is spoken to in person, and the screens are looked at. */
	private static void people(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.command("time set 4000");
		visit.stand(GuestKind.BURR.place.getX() + 0.5, GuestKind.BURR.place.getY(), GuestKind.BURR.place.getZ() + 2.5, 180.0F, 10.0F);
		context.waitTicks(80);
		visit.on(p -> Errands.talk(p, Rounds.find(GuestKind.BURR)));
		context.waitTicks(60);
		visit.photo("story_7_talk");
		context.setScreen(() -> null);
	}

	private static void valleyOpens(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.on(p -> {
			for (Species species : Species.all()) {
				if (Valley.of(p.level()).many("name/") < 30) {
					Naming.write(p, new ItemStack(WoodlandItems.SPECIES.get(species.id())), Places.DESK);
				}
			}
		});
		ValleyVisit.check(visit.server(p -> Valley.parts(Valley.of(p.level()))) == 6, "thirty words open the whole valley");
		context.waitTicks(60);
	}

	private static void lastEvening(final ClientGameTestContext context, final ValleyVisit visit) {
		visit.command("time set 13500");
		atBell(visit);
		context.waitTicks(100);
		for (GuestKind kind : GuestKind.values()) {
			if (kind == GuestKind.HARMONY) {
				continue;
			}
			visit.on(p -> {
				GuestEntity guest = Rounds.find(kind);
				ValleyVisit.check(guest != null, kind + " has come to the fire");
				Valley.change(p, l -> l.with("friend/" + kind.id(), 20));
				for (int memory = 0; memory < 3; memory++) {
					Errands.talk(p, guest);
				}
			});
		}
		ValleyVisit.check(visit.server(p -> Valley.of(p.level()).many("note/")) == 8, "eight notes are found");
		context.waitTicks(5);
		visit.photo("story_8_memory");
		context.setScreen(() -> null);
		visit.stand(0.5, G + 1, 12.5, 180.0F, 8.0F);
		context.waitTicks(60);
		visit.photo("story_9_tea");
		atBell(visit);
		hold(visit, ItemStack.EMPTY);
		use(context);
		context.waitTicks(24 * 17);
		ValleyVisit.check(visit.server(p -> Valley.of(p.level()).has(Valley.HOME)), "the ninth note answers");
		context.waitTicks(60);
		ValleyVisit.check(visit.server(p -> Rounds.find(GuestKind.HARMONY) != null), "the keeper is home");
		visit.stand(0.5, G + 1, 12.5, 180.0F, 8.0F);
		visit.photo("story_10_home");
	}
}
