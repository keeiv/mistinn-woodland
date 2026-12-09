package life.shizune.woodland.test;

import java.util.Optional;
import life.shizune.woodland.nature.Lanterns;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Valley;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A lantern drifts in at dusk and catches in a tree; shaking the tree brings it down, and a tree shaken twice in a day gives once. */
public class WoodlandLanternTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(this.getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("time set 12500");
			visit.stand(-30.5, 67, 40.5, 90.0F, -15.0F);
			context.waitTicks(60);
			ValleyVisit.check(visit.server(p -> Lanterns.send(p.level(), p)), "there is a tree to send a lantern to");
			context.waitTicks(200);
			visit.on(p -> lamp(p).ifPresent(l -> face(p, p.position(), l.position())));
			context.waitTicks(6);
			visit.photo("lantern_coming");
			context.waitTicks(260);
			ValleyVisit.check(visit.server(p -> Valley.of(p.level()).count("lantern") == Lanterns.CAUGHT), "the lantern waits in a tree");
			BlockPos foot = visit.server(p -> new BlockPos(Valley.of(p.level()).count(Lanterns.X), Valley.of(p.level()).count("lantern/y"), Valley.of(p.level()).count(Lanterns.Z)));
			visit.on(p -> lamp(p).ifPresent(l -> face(p, open(p, foot, l.position().add(0.0, 0.5, 0.0)), l.position().add(0.0, 0.5, 0.0))));
			context.waitTicks(40);
			visit.photo("lantern_caught");
			visit.on(p -> {
				p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				p.connection.teleport(foot.getX() + 1.5, foot.getY(), foot.getZ() + 0.5, 90.0F, 0.0F);
			});
			context.waitTicks(10);
			visit.on(p -> {
				int before = Valley.of(p).count("lanterns");
				shake(p, foot);
				ValleyVisit.check(Valley.of(p).count("lanterns") == before + 1 && Valley.of(p.level()).count("lantern") == 0, "the lantern comes down");
				ValleyVisit.check(!p.level().getEntitiesOfClass(ItemEntity.class, new AABB(foot).inflate(6.0, 20.0, 6.0), e -> e.getItem().is(WoodlandItems.PRESENT)).isEmpty(),
					"with a present in it");
				shake(p, foot);
				int things = p.level().getEntitiesOfClass(ItemEntity.class, new AABB(foot).inflate(6.0, 20.0, 6.0)).size();
				int chestnuts = Valley.of(p).count(Valley.CHESTNUTS);
				shake(p, foot);
				ValleyVisit.check(p.level().getEntitiesOfClass(ItemEntity.class, new AABB(foot).inflate(6.0, 20.0, 6.0)).size() == things
					&& Valley.of(p).count(Valley.CHESTNUTS) == chestnuts, "a tree gives once a day");
			});
			context.waitTicks(30);
			visit.photo("lantern_down");
		}
	}

	private static Optional<Display.BlockDisplay> lamp(final ServerPlayer player) {
		return player.level().getEntities(EntityTypes.BLOCK_DISPLAY, player.getBoundingBox().inflate(80.0), d -> d.entityTags().contains("woodland_lantern")).stream().findFirst();
	}

	/** A place on the ground round the tree from where nothing stands between the eye and the lantern. */
	private static Vec3 open(final ServerPlayer player, final BlockPos foot, final Vec3 lamp) {
		for (double far = 9.0; far < 20.0; far += 1.5) {
			for (int turn = 0; turn < 16; turn++) {
				double angle = turn * Math.PI / 8.0;
				int x = Mth.floor(foot.getX() + 0.5 + Math.cos(angle) * far);
				int z = Mth.floor(foot.getZ() + 0.5 + Math.sin(angle) * far);
				BlockPos ground = player.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z));
				Vec3 feet = Vec3.atBottomCenterOf(ground);
				Vec3 eye = feet.add(0.0, 1.62, 0.0);
				if (!player.level().getBlockState(ground.below()).is(BlockTags.LEAVES)
					&& player.level().clip(new ClipContext(eye, lamp, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
					return feet;
				}
			}
		}
		return player.position();
	}

	private static void face(final ServerPlayer player, final Vec3 feet, final Vec3 at) {
		Vec3 look = at.subtract(feet.add(0.0, 1.62, 0.0));
		float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)));
		player.connection.teleport(feet.x, feet.y, feet.z, yaw, pitch);
	}

	private static void shake(final ServerPlayer player, final BlockPos foot) {
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(foot.above()), Direction.EAST, foot.above(), false);
		player.gameMode.useItemOn(player, player.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
	}
}
