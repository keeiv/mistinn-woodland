package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import life.shizune.woodland.Woodland;
import life.shizune.woodland.garden.FlowerBlock;
import life.shizune.woodland.garden.Hue;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.House;
import life.shizune.woodland.world.Renewal;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * 山谷誌. On the last day of every season Whorl walks round the middle of the valley and writes a page about it: how
 * many bells it deserves out of five, a line on what it is like, and one thing it would be glad of. Whorl looks only at
 * what stands under the open sky (furniture put out of doors, flowers and how many colours of them) and at what has been
 * built together; nothing inside anybody's house is anybody's business. The first time it comes to five bells Whorl
 * gives a little globe of the valley.
 */
public final class Journal {
	/** How far from the bell the walk goes, every way. */
	private static final int REACH = 80;
	/** When it is enough: furniture out of doors, flowers, colours of flowers, things built. */
	private static final int DECOR = 20;
	private static final int FLOWERS = 40;
	private static final int HUES = 6;
	private static final int BUILT = 15;
	/** What each of them can add, after the one bell any valley has; together four. */
	private static final double[] WEIGHT = {1.5, 1.0, 0.5, 1.0};
	public static final String[] TIPS = {"decor", "flowers", "hues", "built"};
	/** Has the ground of the walk loaded wherever anybody happens to be; lets go by itself after a minute. Never saved. */
	private static final TicketType WALK = Registry.register(BuiltInRegistries.TICKET_TYPE, Woodland.id("journal_walk"), new TicketType(1200L, TicketType.FLAG_LOADING));

	private Journal() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 90 && Renewal.valley(server) && Valley.of(server).has(Valley.RUNG)) {
				write(server);
				server.getPlayerList().getPlayers().forEach(Journal::bring);
			}
		});
	}

	/** On the last morning of a season, once: the walk, and the page. */
	private static void write(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		Ledger valley = Valley.of(server);
		int today = Almanac.day(level) + 1;
		if (Almanac.dayOfSeason(level) != Almanac.DAYS_IN_SEASON || Almanac.hour(level) < 6.0 || valley.count("journal/day") == today
			|| !GuestKind.WHORL.here(valley) || !loaded(level)) {
			return;
		}
		double[] parts = look(level, valley);
		int tip = 0;
		for (int i = 0; i < parts.length; i++) {
			if (parts[i] < parts[tip]) {
				tip = i;
			}
		}
		int bells = bells(parts);
		int lowest = tip;
		Valley.change(server, l -> l.with("journal/day", today).with("journal/n", l.count("journal/n") + 1).with("journal/bells", bells)
			.with("journal/tip", lowest + 1));
	}

	/** How many bells the four come to. */
	public static int bells(final double[] parts) {
		double points = 0.0;
		for (int i = 0; i < parts.length; i++) {
			points += parts[i] * WEIGHT[i];
		}
		return Math.clamp(1 + Math.round(points), 1, 5);
	}

	/** Whether all the ground of the walk is loaded; what is not is asked for, and the walk waits for it. */
	private static boolean loaded(final ServerLevel level) {
		boolean all = true;
		for (int x = -REACH >> 4; x <= REACH >> 4; x++) {
			for (int z = -REACH >> 4; z <= REACH >> 4; z++) {
				if (level.getChunkSource().getChunkNow(x, z) == null) {
					level.getChunkSource().addTicketWithRadius(WALK, new ChunkPos(x, z), 0);
					all = false;
				}
			}
		}
		return all;
	}

	/** How far along each of the four is, from nought to one, counting only the ground that is loaded. */
	public static double[] look(final ServerLevel level, final Ledger valley) {
		Set<Block> furniture = new HashSet<>(Furniture.all());
		int decor = 0;
		int flowers = 0;
		Set<Hue> hues = EnumSet.noneOf(Hue.class);
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int x = -REACH; x <= REACH; x++) {
			for (int z = -REACH; z <= REACH; z++) {
				if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
					continue;
				}
				int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
				for (int y = top - 2; y <= top; y++) {
					BlockState state = level.getBlockState(at.set(x, y, z));
					if (furniture.contains(state.getBlock())) {
						decor++;
					} else if (state.getBlock() instanceof FlowerBlock flower) {
						flowers++;
						hues.add(flower.hue());
					}
				}
			}
		}
		long works = Arrays.stream(Work.values()).filter(w -> valley.has("work/" + w.id())).count();
		int built = (int) works + Homes.many(valley) + House.stage(valley.count(House.SITE.built()));
		return new double[] {Math.min(1.0, decor / (double) DECOR), Math.min(1.0, flowers / (double) FLOWERS), Math.min(1.0, hues.size() / (double) HUES),
			Math.min(1.0, built / (double) BUILT)};
	}

	/** Brings the newest page to somebody who has not read it. */
	private static void bring(final ServerPlayer player) {
		Ledger valley = Valley.of(player.level());
		int edition = valley.count("journal/n");
		if (edition == 0 || Valley.of(player).count("journal/read") >= edition) {
			return;
		}
		int bells = valley.count("journal/bells");
		String tip = TIPS[Math.clamp(valley.count("journal/tip") - 1, 0, TIPS.length - 1)];
		Valley.change(player, l -> l.with("journal/read", edition).with("journals", l.count("journals") + 1).with("journal/best", Math.max(l.count("journal/best"), bells)));
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("tale.woodland.journal.title", edition, "◆".repeat(bells) + "◇".repeat(5 - bells)));
		lines.add(Component.translatable("tale.woodland.journal.bells" + bells));
		lines.add(Component.translatable(bells == 5 ? "tale.woodland.journal.tip.none" : "tale.woodland.journal.tip." + tip));
		Show.to(player, Show.TALE, "", lines);
		if (bells == 5 && !Valley.of(player).has("journal/globe")) {
			Valley.change(player, l -> l.with("journal/globe"));
			Story.give(player, new ItemStack(Furniture.of("valley_globe").asItem()));
			player.sendSystemMessage(Component.translatable("message.woodland.journal.globe"), false);
		}
	}
}
