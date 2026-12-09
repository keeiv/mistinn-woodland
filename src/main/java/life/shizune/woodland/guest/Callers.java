package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import life.shizune.woodland.item.SpeciesItem;
import life.shizune.woodland.nature.Naming;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandEntities;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Places;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * The coming and going of those who pass through. Whoever is here waits by the fire for as long as it takes; only the
 * morning after somebody has spoken to it does it go on, and a day later the next one comes. Whoever has told somebody
 * two of its tales can be asked to stay, and then lives here for good.
 */
public final class Callers {
	/** How many parts of the valley the bell must carry over before word of it gets about. */
	private static final int PARTS = 2;
	private static final int TALES = 4;
	private static final int LINES = 12;
	/** What it has to say besides, once it lives here. */
	private static final int AT_HOME = 8;
	/** Tales somebody must have heard before they may ask it to stay. */
	private static final int FRIENDS = 2;
	/** How far from where it ought to be it goes there the short way, if nobody sees. */
	private static final double FAR = 26.0;
	/** Star shards for being shown how. */
	private static final int LESSON = 3;
	private static final double EARSHOT = 10.0;
	/** Past any number of visits. */
	private static final int LIVES = 1_000_000;
	/** Open ground round the fire; it takes the first that nobody has built on. */
	private static final int[][] SPOTS = {{9, 5}, {8, 10}, {-9, 8}, {-8, 2}, {4, 16}, {-5, 15}};

	private static final Map<Caller, CallerEntity> OUT = new EnumMap<>(Caller.class);

	private Callers() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> OUT.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 20 && Valley.of(server).has(Valley.RUNG) && Valley.parts(Valley.of(server)) >= PARTS) {
				round(server);
			}
		});
	}

	/** One of them, if it is out in the world near anybody. */
	public static @Nullable CallerEntity find(final Caller kind) {
		CallerEntity there = OUT.get(kind);
		return there == null || there.isRemoved() ? null : there;
	}

	private static void round(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		Ledger valley = Valley.of(server);
		Caller here = Caller.here(valley);
		for (Caller kind : Caller.values()) {
			boolean lives = kind.settled(valley);
			CallerEntity standing = find(kind);
			if (standing != null && kind != here && !lives) {
				standing.discard();
			} else if (lives) {
				keep(level, kind, kind.place(Almanac.hour(level)));
			}
		}
		CallerEntity standing = here == null ? null : find(here);
		int today = Almanac.day(level) + 1;
		if (here == null) {
			if (today != valley.count("callergone")) {
				next(server, valley);
			}
			return;
		}
		boolean spoken = valley.count("called") != 0 && valley.count("called") != today;
		if (spoken && (standing == null || level.getNearestPlayer(standing, 24.0) == null)) {
			Valley.change(server, l -> l.with("caller", 0).with("called", 0).with("callergone", today));
			return;
		}
		if (standing == null && level.isPositionEntityTicking(Places.FIRE)) {
			make(level, here, spot(level));
		}
	}

	private static void make(final ServerLevel level, final Caller kind, final BlockPos at) {
		CallerEntity made = new CallerEntity(WoodlandEntities.CALLER, level);
		made.kind(kind);
		made.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90.0F, 0.0F);
		if (level.addFreshEntity(made)) {
			OUT.put(kind, made);
		}
	}

	/** Sees to it that one who lives here is where it ought to be at this hour. */
	private static void keep(final ServerLevel level, final Caller kind, final BlockPos at) {
		CallerEntity there = find(kind);
		if (there != null && there.blockPosition().distSqr(at) > FAR * FAR && level.getNearestPlayer(there, FAR) == null) {
			there.discard();
			there = null;
		}
		if (there == null && level.isPositionEntityTicking(at)) {
			make(level, kind, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at));
		}
	}

	/** Where each of them sits down for tea. */
	static BlockPos seat(final int which) {
		return new BlockPos(SPOTS[which + 1][0], Places.FIRE.getY(), SPOTS[which + 1][1]);
	}

	/** The next in turn of those who still pass through, if there are any. */
	private static void next(final MinecraftServer server, final Ledger valley) {
		int last = valley.count("callerlast");
		for (int i = 0; i < Caller.values().length; i++) {
			int which = (last + i) % Caller.values().length;
			if (!Caller.values()[which].settled(valley)) {
				come(server, which + 1);
				return;
			}
		}
	}

	/** The next one, counted from one, has come. */
	private static void come(final MinecraftServer server, final int next) {
		Valley.change(server, l -> l.with("caller", next).with("callerlast", next).with("callers", l.count("callers") + 1));
		Component news = Component.translatable("message.woodland.caller", Component.translatable("guest.woodland." + Caller.values()[next - 1].id()));
		server.getPlayerList().getPlayers().forEach(p -> p.sendSystemMessage(news));
	}

	/** Where it stays: near the fire, where the ground is still as it was. */
	static BlockPos spot(final ServerLevel level) {
		for (int[] spot : SPOTS) {
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot[0], spot[1]);
			if (y == Places.FIRE.getY()) {
				return new BlockPos(spot[0], y, spot[1]);
			}
		}
		return Places.FIRE.offset(5, 0, 5);
	}

	private static @Nullable CallerEntity near(final ServerPlayer player, final String id) {
		Caller kind = Caller.byId(id);
		CallerEntity caller = kind == null ? null : find(kind);
		return caller != null && caller.level() == player.level() && caller.distanceTo(player) < EARSHOT ? caller : null;
	}

	/** Speaks to it: the first time it says who it is, after that whatever comes to mind. */
	public static void talk(final ServerPlayer player, final CallerEntity caller) {
		int today = Almanac.day(player.level()) + 1;
		boolean lives = caller.kind().settled(Valley.of(player.level()));
		if (!lives) {
			Valley.change(player.level().getServer(), l -> l.count("called") == 0 ? l.with("called", today) : l);
		}
		String key = "caller.woodland." + caller.id() + ".";
		if (!Valley.of(player).has("caller/" + caller.id())) {
			Valley.change(player, l -> l.with("caller/" + caller.id()));
			say(player, caller, List.of(Component.translatable(key + "first.1"), Component.translatable(key + "first.2")));
			return;
		}
		caller.hum(0.6F);
		// one after another, so that nothing is said twice before all of it has been said once
		int said = Valley.of(player).count("chat/" + caller.id());
		Valley.change(player, l -> l.with("chat/" + caller.id(), said + 1));
		if (lives) {
			int at = said % (AT_HOME + LINES);
			say(player, caller, List.of(Component.translatable(at < AT_HOME ? key + "home." + (at + 1) : key + (at - AT_HOME + 1))));
			return;
		}
		say(player, caller, List.of(Component.translatable(key + (1 + said % LINES))));
	}

	private static void say(final ServerPlayer player, final CallerEntity caller, final List<Component> lines) {
		List<String> options = new ArrayList<>(List.of("trade"));
		if (caller.kind() == Caller.TALLY && lesson(Valley.of(player)) != null) {
			options.add("stars");
		}
		if (tale(player, caller) > 0) {
			options.add("tale");
		}
		if (asks(player, caller)) {
			options.add("stay");
		}
		Show.to(player, Show.TALK, caller.id(), lines, options.toArray(String[]::new));
	}

	/** Whether somebody may ask it to stay: they know it, the bell carries to its corner, and nobody has yet. */
	private static boolean asks(final ServerPlayer player, final CallerEntity caller) {
		Ledger valley = Valley.of(player.level());
		return Valley.of(player).count("told/" + caller.id()) >= FRIENDS && !caller.kind().settled(valley) && caller.kind().nook().zone.ordinal() < Valley.parts(valley);
	}

	/** It stays. Until its house is up it looks at the ground there, which it likes. */
	private static void stay(final ServerPlayer player, final CallerEntity caller) {
		if (!asks(player, caller)) {
			return;
		}
		int today = Almanac.day(player.level()) + 1;
		Valley.change(player.level().getServer(), l -> l.with("settled/" + caller.id()).with("caller", 0).with("called", 0).with("callergone", today));
		// so that the first thing it says at home is about home
		Valley.change(player, l -> l.with("chat/" + caller.id(), 0));
		caller.kind().nook().settle(player.level());
		caller.hum(1.4F);
		player.level().sendParticles(ParticleTypes.HEART, caller.getX(), caller.getEyeY() + 0.6, caller.getZ(), 4, 0.3, 0.2, 0.3, 0.0);
		String key = "caller.woodland." + caller.id() + ".stay.";
		say(player, caller, List.of(Component.translatable(key + 1), Component.translatable(key + 2),
			Component.translatable("message.woodland.settled", caller.getName(), Component.translatable("place.woodland." + caller.kind().nook().zone.getSerializedName()))));
	}

	/** Which of its visits this is; whoever lives here has something new every day. */
	private static int visit(final ServerPlayer player, final CallerEntity caller) {
		return caller.kind().settled(Valley.of(player.level())) ? LIVES + Almanac.day(player.level()) : Valley.of(player.level()).count("callers");
	}

	/** The next tale it has for somebody, one each time it comes; none when they have heard this time's, or all. */
	private static int tale(final ServerPlayer player, final CallerEntity caller) {
		Ledger person = Valley.of(player);
		int told = person.count("told/" + caller.id());
		return told >= TALES || person.count("heard/" + caller.id()) == visit(player, caller) ? 0 : told + 1;
	}

	/** An answer given to it. */
	public static void answer(final ServerPlayer player, final String what, final String id) {
		CallerEntity caller = near(player, id);
		if (caller == null) {
			return;
		}
		caller.listen(player);
		switch (what) {
			case "tale" -> tell(player, caller);
			case "stay" -> stay(player, caller);
			case "stars" -> stars(player, caller);
			default -> Show.to(player, Show.SHOP, id, List.of(),
				caller.kind().wares.stream().map(w -> Goods.id(w.item()) + " " + w.many() + " " + w.price()).toArray(String[]::new));
		}
	}

	private static void tell(final ServerPlayer player, final CallerEntity caller) {
		int which = tale(player, caller);
		if (which == 0) {
			return;
		}
		int visit = visit(player, caller);
		Valley.change(player, l -> l.with("told/" + caller.id(), which).with("heard/" + caller.id(), visit));
		List<Component> lines = new ArrayList<>();
		for (int i = 1; i <= 3; i++) {
			lines.add(Component.translatable("caller.woodland." + caller.id() + ".tale." + which + "." + i));
		}
		if (which == TALES) {
			ItemStack parting = new ItemStack(Furniture.of(caller.kind().parting), caller.kind() == Caller.SKEIN ? 4 : 1);
			lines.add(Component.translatable("caller.woodland.parting", caller.getName(), parting.getHoverName()));
			Story.give(player, parting);
		}
		say(player, caller, lines);
	}

	/** The next thing made of star shards that somebody does not know how to make. */
	private static Goods.@Nullable Recipe lesson(final Ledger person) {
		return Goods.RECIPES.stream().filter(r -> r.ofStars() && !r.known(person)).findFirst().orElse(null);
	}

	private static void stars(final ServerPlayer player, final CallerEntity caller) {
		Goods.Recipe recipe = lesson(Valley.of(player));
		if (recipe == null) {
			return;
		}
		if (player.getInventory().countItem(WoodlandItems.STAR_SHARD) < LESSON) {
			say(player, caller, List.of(Component.translatable("caller.woodland.tally.need", LESSON)));
			return;
		}
		Errands.take(player, WoodlandItems.STAR_SHARD, LESSON);
		Valley.change(player, l -> l.with("recipe/" + Goods.id(recipe.result())));
		caller.hum(1.0F);
		say(player, caller, List.of(Component.translatable("caller.woodland.tally.learnt", new ItemStack(recipe.result()).getHoverName())));
	}

	/** Buys something from it, or sells it what it is after. */
	public static void trade(final ServerPlayer player, final String id, final String about, final int many, final boolean buying) {
		CallerEntity caller = near(player, id);
		if (caller == null) {
			return;
		}
		if (buying) {
			for (Goods.Ware ware : caller.kind().wares) {
				if (Goods.id(ware.item()).equals(about) && Valley.of(player).count(Valley.CHESTNUTS) >= ware.price()) {
					Valley.pay(player, -ware.price());
					Story.give(player, new ItemStack(ware.item(), ware.many()));
					Errands.chink(player);
				}
			}
			return;
		}
		Item item = Goods.item(about);
		int sold = Math.min(many, player.getInventory().countItem(item));
		boolean named = !(item instanceof SpeciesItem species) || !Naming.unnamed(player.level(), species.species());
		if (named && sold > 0 && caller.kind().price(item) > 0) {
			Errands.take(player, item, sold);
			Valley.pay(player, caller.kind().price(item) * sold);
			Errands.chink(player);
		}
	}
}
