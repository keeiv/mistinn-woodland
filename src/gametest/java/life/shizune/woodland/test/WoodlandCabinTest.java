package life.shizune.woodland.test;

import java.util.List;
import life.shizune.woodland.guest.GuestEntity;
import life.shizune.woodland.guest.GuestKind;
import life.shizune.woodland.guest.Homes;
import life.shizune.woodland.guest.Rounds;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.House;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Six parts of the cottage make six homes for the neighbours, and late at night each of them is in its own. */
@SuppressWarnings("UnstableApiUsage")
public final class WoodlandCabinTest implements FabricClientGameTest {
	private static final List<GuestKind> WITHOUT = List.of(GuestKind.BURR, GuestKind.LONGREED, GuestKind.KETTLE, GuestKind.FROND, GuestKind.PATTER, GuestKind.HARMONY);

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (ValleyVisit visit = new ValleyVisit(context, true)) {
			visit.command("gamerule send_command_feedback false");
			visit.command("time set 4000");
			visit.stand(0.5, 80, 0.5, 0.0F, 40.0F);
			visit.command("gamemode spectator @a");
			context.waitTicks(220);
			ValleyVisit.check(visit.server(p -> WITHOUT.stream().noneMatch(k -> Homes.has(k, Valley.of(p.level())))), "no timber, no homes");
			visit.on(p -> House.SITE.rebuild(p.level(), 0, House.MOST));
			for (GuestKind kind : WITHOUT) {
				BlockPos door = Homes.nook(kind).door();
				visit.stand(door.getX() + 0.5, door.getY() + 25.0, door.getZ() + 0.5, 0.0F, 80.0F);
				context.waitFor(mc -> Homes.has(kind, Valley.of(mc.level)), 1800);
				for (boolean near : new boolean[] {false, true}) {
					visit.on(p -> {
						Vec3 to = Vec3.atBottomCenterOf(door).add(0.0, 1.5, 0.0);
						Vec3 out = Vec3.atBottomCenterOf(door).subtract(Vec3.atBottomCenterOf(Homes.nook(kind).site.middle())).multiply(1.0, 0.0, 1.0).normalize();
						Vec3 eye = near ? to.add(out.scale(0.4)).add(0.0, -1.5, 0.0) : WoodlandCallerTest.clear(p, to, out);
						Vec3 look = near ? out.scale(-1.0) : to.subtract(eye);
						p.connection.teleport(eye.x, eye.y, eye.z, (float) Math.toDegrees(Math.atan2(-look.x, look.z)), near ? 12.0F : 2.0F);
					});
					context.waitTicks(60);
					visit.photo("cabin_" + kind.id() + (near ? "_in" : "_out"));
				}
			}
			visit.command("time set 18500");
			for (GuestKind kind : WITHOUT) {
				BlockPos bed = Homes.nook(kind).bed();
				ValleyVisit.check(visit.server(p -> Rounds.target(kind, p.level())).equals(bed), kind + " goes home at night");
				visit.stand(bed.getX() + 0.5, bed.getY() + 9.0, bed.getZ() + 0.5, 0.0F, 80.0F);
				context.waitFor(mc -> mc.level.getEntitiesOfClass(GuestEntity.class, new AABB(bed).inflate(1.5), g -> g.kind() == kind && g.dozing()).size() == 1, 3600);
			}
			Vec3 pot = Vec3.atBottomCenterOf(Homes.nook(GuestKind.KETTLE).door());
			visit.stand(pot.x + 2.0, pot.y + 0.5, pot.z - 6.0, 18.0F, 2.0F);
			visit.photo("cabin_night");
		}
	}
}
