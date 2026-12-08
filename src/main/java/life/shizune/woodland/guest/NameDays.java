package life.shizune.woodland.guest;

import java.util.List;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Renewal;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 名字日. Everybody has a day in the year when their name is a little theirs again. A cake that day makes them happy; so
 * does one a week later, because the day is not over until there has been cake. The traveller has one too, the day the
 * bell first rang for them, and something comes with the post.
 */
public final class NameDays {
	private static final int YEAR = Almanac.DAYS_IN_SEASON * 4;
	/** How well somebody must know a guest to be told. */
	private static final int KNOWN = 4;

	private NameDays() {
	}

	static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 70 && Renewal.valley(server) && Valley.of(server).has(Valley.RUNG)) {
				server.getPlayerList().getPlayers().forEach(NameDays::morning);
			}
		});
	}

	/** The day of the year, from nought. */
	private static int of(final GuestKind kind) {
		return kind.ordinal() * 3 + 2;
	}

	private static int year(final Level level) {
		return Math.floorDiv(Almanac.day(level), YEAR) + 1;
	}

	/** Whether a guest's day has come this year and there has been no cake from somebody yet. */
	public static boolean open(final Level level, final Ledger person, final GuestKind kind) {
		return kind.here(Valley.of(level)) && person.count("friend/" + kind.id()) >= KNOWN && Math.floorMod(Almanac.day(level), YEAR) >= of(kind) && person.count("cake/" + kind.id()) != year(level);
	}

	/** Once a day: whose day it is, and whether it is a year since somebody came. */
	private static void morning(final ServerPlayer player) {
		int today = Almanac.day(player.level()) + 1;
		Ledger person = Valley.of(player);
		if (person.count("morning") == today) {
			return;
		}
		Valley.change(player, l -> l.with("morning", today).with("came", l.count("came") == 0 ? today : l.count("came")));
		for (GuestKind kind : GuestKind.values()) {
			if (Math.floorMod(today - 1, YEAR) == of(kind) && open(player.level(), person, kind)) {
				player.sendSystemMessage(Component.translatable("message.woodland.nameday", Component.translatable("guest.woodland." + kind.id())), false);
			}
		}
		int years = person.count("came") == 0 ? 0 : (today - person.count("came")) / YEAR;
		if (years > person.count("years")) {
			Valley.change(player, l -> l.with("years", years));
			Story.give(player, new ItemStack(WoodlandItems.PRESENT));
			Show.to(player, Show.TALE, "", List.of(Component.translatable("tale.woodland.year.1"), Component.translatable("tale.woodland.year.2"), Component.translatable("tale.woodland.year.3")));
		}
	}

	/** A cake for somebody whose day it is, or was. */
	static boolean cake(final ServerPlayer player, final GuestEntity guest, final ItemStack held) {
		GuestKind kind = guest.kind();
		if (!held.is(WoodlandItems.DISHES.get("birthday_cake")) || !open(player.level(), Valley.of(player), kind)) {
			return false;
		}
		held.shrink(1);
		Valley.change(player, l -> l.with("cake/" + kind.id(), year(player.level())).with("cakes", l.count("cakes") + 1));
		Errands.befriend(player, kind, 5);
		guest.hum(1.4F);
		player.level().sendParticles(ParticleTypes.WAX_ON, guest.getX(), guest.getY() + 1.3, guest.getZ(), 24, 0.6, 0.5, 0.6, 1.0);
		Errands.say(player, guest, List.of(Component.translatable("talk.woodland." + kind.id() + ".nameday", player.getDisplayName()),
			Component.translatable("talk.woodland.nameday.half", guest.getName())));
		Story.give(player, new ItemStack(WoodlandItems.PRESENT));
		return true;
	}
}
