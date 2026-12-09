package life.shizune.woodland.test;

import java.util.stream.Stream;
import life.shizune.woodland.block.MailboxBlock;
import life.shizune.woodland.guest.Goods;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Kitchen;
import life.shizune.woodland.guest.Post;
import life.shizune.woodland.guest.Talk;
import life.shizune.woodland.nature.WildEntity;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandBlocks;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Rim;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The letterbox, the stones along the rim, and what comes in a bottle. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandPostTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.on(p -> {
				for (Post.Letter letter : Post.letters()) {
					GuestKind.byId(letter.from());
					ValleyVisit.check(!Post.gift(letter.gift()).isEmpty(), "a gift in " + letter.id());
				}
			});
			visit.stand(16.5, 66.0, -3.5, 160.0F, 12.0F);
			visit.photo("post_empty");
			visit.on(p -> {
				Valley.change(p.level().getServer(), l -> l.with("name/inkdrop"));
				Valley.change(p, l -> l.with("postday", 0));
			});
			context.waitTicks(50);
			ValleyVisit.check(visit.server(p -> p.level().getBlockState(Rim.MAILBOX).getValue(MailboxBlock.FULL)), "the flag goes up for a letter");
			visit.photo("post_flag");
			open(visit);
			context.waitTicks(10);
			visit.photo("post_first");
			ValleyVisit.check(visit.server(p -> p.getInventory().hasAnyMatching(s -> s.is(Furniture.of("paper_lamp").asItem()))), "what was enclosed is in the pouch");
			visit.on(p -> Valley.change(p, l -> {
				Ledger all = l;
				for (GuestKind kind : GuestKind.values()) {
					all = all.with("friend/" + kind.id(), 30);
				}
				return all;
			}));
			for (int day = 1; day < Post.letters().size(); day++) {
				visit.on(p -> Valley.change(p, l -> l.with("postday", 0)));
				context.waitTicks(45);
				open(visit);
			}
			// a letter waiting on the valley (names found, isles, the hall) is not owed yet; every other one has come
			String missing = visit.server(p -> Post.letters().stream()
				.filter(l -> Valley.of(p).count("letter/" + l.id()) == 0 && l.when().stream().allMatch(c -> Talk.fits(c, p, GuestKind.byId(l.from()))))
				.map(Post.Letter::id).toList().toString());
			ValleyVisit.check(missing.equals("[]"), "every letter that is owed can be had (still missing: " + missing + ")");
			context.waitTicks(10);
			visit.photo("post_many");
			visit.on(p -> Valley.change(p, l -> l.with("postday", 0).with("parcelday", -9)));
			context.waitTicks(45);
			ValleyVisit.check(visit.server(p -> Post.waiting(Valley.of(p))), "then small things come");
			open(visit);
			context.waitTicks(10);
			visit.photo("post_small");
			context.setScreen(() -> null);
			visit.command("gamemode spectator @a");
			for (int stone = 1; stone <= Rim.STONES; stone++) {
				BlockPos at = Rim.spot(stone);
				ValleyVisit.check(Rim.stone(at) == stone && visit.server(p -> p.level().getBlockState(at).is(WoodlandBlocks.BOUNDARY_STONE)), "stone " + stone + " stands at " + at.toShortString());
				if (stone % 3 == 1) {
					Vec3 in = new Vec3(16.0 - at.getX(), 0.0, 1.0 - at.getZ()).normalize().scale(4.0);
					float yaw = (float) Math.toDegrees(Math.atan2(in.x, -in.z));
					visit.stand(at.getX() + 0.5 + in.x, at.getY() + 0.5, at.getZ() + 0.5 + in.z, yaw, 14.0F);
					visit.photo("post_stone_" + stone);
				}
			}
			visit.command("gamemode survival @a");
			visit.stand(16.5, 66.0, -3.5, 160.0F, 12.0F);
			int before = visit.server(WoodlandPostTest::known);
			visit.on(p -> {
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WoodlandItems.DRIFT_BOTTLE));
				WoodlandItems.DRIFT_BOTTLE.use(p.level(), p, InteractionHand.MAIN_HAND);
			});
			int after = visit.server(WoodlandPostTest::known);
			ValleyVisit.check(after == before + 1, "a bottle teaches something (" + before + " known before, " + after + " after)");
			visit.on(p -> Furniture.all().stream().skip(26).limit(26).forEach(b -> p.getInventory().add(new ItemStack(b))));
			context.waitTicks(30);
			visit.photo("post_bottle");
			visit.stand(44.5, 66.0, 10.5, 90.0F, 10.0F);
			context.waitFor(mc -> mc.level.getEntitiesOfClass(WildEntity.class, mc.player.getBoundingBox().inflate(44.0)).stream().anyMatch(w -> w.item().is(WoodlandItems.DRIFT_BOTTLE)), 4000);
			ValleyVisit.check(true, "the stream brings one");
		}
	}

	private static int known(final ServerPlayer player) {
		// a bottle may teach a dish as well as a thing to make
		return (int) Stream.concat(Goods.RECIPES.stream(), Kitchen.DISHES.stream()).filter(r -> r.known(Valley.of(player))).count();
	}

	private static void open(final ValleyVisit visit) {
		visit.on(Post::open);
	}
}
