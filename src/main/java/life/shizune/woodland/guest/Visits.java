package life.shizune.woodland.guest;

import java.util.List;
import life.shizune.woodland.garden.FlowerBlock;
import life.shizune.woodland.home.CharmBlock;
import life.shizune.woodland.home.DisplayBlock;
import life.shizune.woodland.home.HomeBlock;
import life.shizune.woodland.home.HungBlock;
import life.shizune.woodland.home.LampBlock;
import life.shizune.woodland.home.SeatBlock;
import life.shizune.woodland.home.StorageBlock;
import life.shizune.woodland.home.StoveBlock;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.House;
import life.shizune.woodland.world.Places;
import life.shizune.woodland.world.ValleyShape;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Around noon somebody comes to see the traveller's house, once it is more than one room. It looks about, says what
 * caught its eye and leaves something small. Nothing is counted or graded.
 */
final class Visits {
	private static final double FROM = 11.5;
	private static final double TO = 14.0;
	/** Round the house with everything that is ever built on, cellar and upper floor too. */
	private static final AABB HOUSE = new AABB(13, ValleyShape.GROUND - 5, -24, 27, ValleyShape.GROUND + 12, -9);

	private Visits() {
	}

	static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			int today = Almanac.day(server.overworld()) + 1;
			if (server.getTickCount() % 100 == 30 && Valley.of(server).count("visitday") != today) {
				GuestKind kind = today(server.overworld());
				if (kind != null) {
					Valley.change(server, l -> l.with("visitday", today));
					Component news = Component.translatable("message.woodland.visit", Component.translatable("guest.woodland." + kind.id()));
					server.getPlayerList().getPlayers().forEach(p -> Show.notice(p, news));
				}
			}
		});
	}

	/** Who is at the door just now, if anybody: not every day, never the moth, who sleeps then, nor on a contest day, when everybody is out. */
	static @Nullable GuestKind today(final Level level) {
		Ledger valley = Valley.of(level);
		double hour = Almanac.hour(level);
		if (hour < FROM || hour >= TO || House.stage(valley.count(House.SITE.built())) < 1 || Contest.today(level) != null) {
			return null;
		}
		int day = Almanac.day(level);
		GuestKind kind = GuestKind.values()[Math.floorMod(day * 5 + 2, GuestKind.values().length)];
		return Math.floorMod(day, 3) == 2 || kind == GuestKind.NIGHTPOST || !kind.here(valley) ? null : kind;
	}

	/** Says what it makes of the place; once a day, and only where it can see it. */
	static boolean look(final ServerPlayer player, final GuestEntity guest) {
		int today = Almanac.day(player.level()) + 1;
		if (today(player.level()) != guest.kind() || Valley.of(player).count("visited") == today || guest.position().distanceTo(Vec3.atBottomCenterOf(Places.COTTAGE)) > 5.0) {
			return false;
		}
		Valley.change(player, l -> l.with("visited", today).with("visits", l.count("visits") + 1));
		Errands.befriend(player, guest.kind(), 2);
		ItemStack present = player.getRandom().nextBoolean() ? new ItemStack(Goods.present(player.getRandom()))
			: new ItemStack(List.copyOf(WoodlandItems.DISHES.values()).get(player.getRandom().nextInt(WoodlandItems.DISHES.size())));
		Errands.say(player, guest, List.of(Component.translatable("talk.woodland." + guest.kind().id() + ".visit", player.getDisplayName()), remark(player.level(), player.getRandom()),
			Component.translatable("visit.woodland.present", present.getHoverName())));
		Story.give(player, present);
		return true;
	}

	private static Component remark(final ServerLevel level, final RandomSource random) {
		List<Block> seen = level.getBlockStatesIfLoaded(HOUSE).map(BlockBehaviour.BlockStateBase::getBlock).filter(b -> b instanceof HomeBlock || b instanceof FlowerBlock).distinct().toList();
		if (seen.isEmpty()) {
			return Component.translatable("visit.woodland.bare");
		}
		Block block = seen.get(random.nextInt(seen.size()));
		return Component.translatable("visit.woodland." + sort(block), block.getName());
	}

	private static String sort(final Block block) {
		String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
		return switch (block) {
			case FlowerBlock flower -> "flower";
			case SeatBlock seat -> "seat";
			case LampBlock lamp -> "lamp";
			case HungBlock hung -> "hung";
			case StorageBlock storage -> "storage";
			case DisplayBlock display -> "display";
			case CharmBlock charm -> "charm";
			case StoveBlock stove -> "stove";
			default -> id.startsWith("rug_") || id.endsWith("_mat") ? "rug" : id.endsWith("table") || id.endsWith("desk") ? "table" : "thing";
		};
	}
}
