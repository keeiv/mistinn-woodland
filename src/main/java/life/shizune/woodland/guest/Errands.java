package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import life.shizune.woodland.item.SpeciesItem;
import life.shizune.woodland.nature.Naming;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.net.Ask;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandBlocks;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Store;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;

/** Everything people do for and with each other: talking, asking, giving, buying, making, building. */
public final class Errands {
	/** Friendship at which each of a guest's three memories comes up. */
	private static final int[] MEMORIES = {4, 10, 18};
	private static final int MOST = 64;
	private static final double EARSHOT = 10.0;

	private Errands() {
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(Show.TYPE, Show.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Ask.TYPE, Ask.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Ask.TYPE, (ask, context) -> answer(context.player(), ask));
	}

	private static void answer(final ServerPlayer player, final Ask ask) {
		int many = Math.clamp(ask.many(), 1, MOST);
		switch (ask.what()) {
			case "buy", "sell" -> {
				// with one who passes through, its name stands before what is wanted
				int gap = ask.about().indexOf(' ');
				if (gap > 0) {
					Callers.trade(player, ask.about().substring(0, gap), ask.about().substring(gap + 1), many, ask.what().equals("buy"));
				} else if (ask.what().equals("buy")) {
					buy(player, ask.about());
				} else {
					sell(player, ask.about(), many);
				}
			}
			case "trade", "tale", "stars" -> Callers.answer(player, ask.what(), ask.about());
			case "make" -> make(player, ask.about(), many);
			case "creative" -> creative(player);
			case "pay", "build", "restyle" -> {
				GuestEntity burr = near(player, "burr");
				if (burr != null && Valley.of(player.level()).has(Valley.RUNG)) {
					Homestead.answer(player, burr, ask);
				}
			}
			case "gift", "want", "work", "shop", "house", "more" -> {
				GuestEntity guest = near(player, ask.about());
				if (guest != null) {
					guest.listen(player);
					with(player, guest, ask.what());
				}
			}
			default -> {
				// an answer this version does not know
			}
		}
	}

	private static @org.jspecify.annotations.Nullable GuestEntity near(final ServerPlayer player, final String id) {
		for (GuestKind kind : GuestKind.values()) {
			GuestEntity guest = kind.id().equals(id) ? Rounds.find(kind) : null;
			if (guest != null && guest.distanceTo(player) < EARSHOT) {
				return guest;
			}
		}
		return null;
	}

	private static void with(final ServerPlayer player, final GuestEntity guest, final String what) {
		switch (what) {
			case "gift" -> gift(player, guest);
			case "want" -> want(player, guest);
			case "work" -> work(player, guest);
			case "shop" -> openShop(player);
			case "house" -> Show.to(player, Show.HOUSE, "", List.of());
			default -> talk(player, guest);
		}
	}

	static void befriend(final ServerPlayer player, final GuestKind kind, final int by) {
		Valley.change(player, l -> l.with("friend/" + kind.id(), l.count("friend/" + kind.id()) + by));
	}

	/** Somebody is spoken to. A memory comes first; then two lines a day; after that the guest just hums. */
	public static void talk(final ServerPlayer player, final GuestEntity guest) {
		GuestKind kind = guest.kind();
		Ledger person = Valley.of(player);
		int friend = person.count("friend/" + kind.id());
		int had = person.count("memory/" + kind.id());
		if (kind != GuestKind.HARMONY && Valley.of(player.level()).has(Valley.RUNG) && had < MEMORIES.length && friend >= MEMORIES[had]) {
			memory(player, guest, had + 1);
			return;
		}
		int today = Almanac.day(player.level()) + 1;
		String key = "talked/" + kind.id();
		int talks = person.count(key) / 4 == today ? person.count(key) % 4 : 0;
		String line = talks < 2 ? Talk.pick(player, kind) : null;
		if (line == null) {
			guest.hum(0.8F);
			say(player, guest, List.of(Component.translatable("talk.woodland." + kind.id() + ".quiet")));
			return;
		}
		if (talks == 0) {
			befriend(player, kind, 1);
		}
		Valley.change(player, l -> l.with(key, today * 4 + talks + 1));
		say(player, guest, List.of(Component.translatable(line, player.getDisplayName())));
	}

	/** One of the three things it remembers of the old keeper; with the last it finds its note again. */
	private static void memory(final ServerPlayer player, final GuestEntity guest, final int which) {
		GuestKind kind = guest.kind();
		Valley.change(player, l -> l.with("memory/" + kind.id(), which));
		List<Component> lines = new ArrayList<>();
		for (int i = 1; i <= 3; i++) {
			lines.add(Component.translatable("memory.woodland." + kind.id() + "." + which + "." + i));
		}
		if (which == MEMORIES.length) {
			Valley.change(player.level().getServer(), l -> l.with("note/" + kind.id()));
			guest.hum(1.6F);
			lines.add(Component.translatable("message.woodland.note", guest.getName(), Valley.of(player.level()).many("note/"), GuestKind.notes()));
			if (Story.readyForChord(Valley.of(player.level()))) {
				lines.add(Component.translatable("message.woodland.chord"));
			}
		}
		say(player, guest, lines);
	}

	static void say(final ServerPlayer player, final GuestEntity guest, final List<Component> lines) {
		GuestKind kind = guest.kind();
		List<String> options = new ArrayList<>();
		if (Valley.of(player.level()).has(Valley.RUNG)) {
			if (kind == GuestKind.BURR) {
				options.add("shop");
				options.add("house");
			}
			if (kind == GuestKind.RINGLET && Work.next(Valley.of(player.level())) != null) {
				options.add("work");
			}
			options.add("want");
			options.add("gift");
		}
		Show.to(player, Show.TALK, kind.id(), lines, options.toArray(String[]::new));
	}

	private static void gift(final ServerPlayer player, final GuestEntity guest) {
		GuestKind kind = guest.kind();
		ItemStack held = player.getMainHandItem();
		int today = Almanac.day(player.level()) + 1;
		if (Valley.of(player).count("gift/" + kind.id()) == today) {
			say(player, guest, List.of(Component.translatable("talk.woodland.gift.enough")));
			return;
		}
		if (held.isEmpty() || held.is(WoodlandItems.REED_ROD) || held.is(WoodlandItems.BELL_HEART)) {
			say(player, guest, List.of(Component.translatable("talk.woodland.gift.empty")));
			return;
		}
		Component name = held.getHoverName();
		boolean favourite = held.is(Goods.item("woodland:" + kind.favourite));
		boolean cooked = WoodlandItems.DISHES.containsValue(held.getItem());
		held.shrink(1);
		Valley.change(player, l -> l.with("gift/" + kind.id(), today));
		befriend(player, kind, favourite ? 4 : cooked ? 3 : 2);
		guest.hum(0.8F);
		say(player, guest, List.of(Component.translatable("talk.woodland." + kind.id() + (favourite ? ".gift_loved" : cooked ? ".gift_food" : ".gift"), name)));
	}

	/** A small wish: told once, kept until it is met, never hurried. Each day may bring a new one. */
	private static void want(final ServerPlayer player, final GuestEntity guest) {
		GuestKind kind = guest.kind();
		Ledger person = Valley.of(player);
		int today = Almanac.day(player.level()) + 1;
		String key = "want/" + kind.id();
		if (person.count(key) == 0) {
			if (person.count("met/" + kind.id()) == today) {
				say(player, guest, List.of(Component.translatable("talk.woodland.want.none")));
				return;
			}
			int wish = wish(player, kind);
			Valley.change(player, l -> l.with(key, wish));
			say(player, guest, List.of(Component.translatable("talk.woodland.want.ask", number(wish), new ItemStack(wished(wish)).getHoverName())));
			return;
		}
		int wish = person.count(key);
		Item item = wished(wish);
		if (player.getInventory().countItem(item) < number(wish)) {
			say(player, guest, List.of(Component.translatable("talk.woodland.want.wait", number(wish), new ItemStack(item).getHoverName())));
			return;
		}
		take(player, item, number(wish));
		Valley.change(player, l -> l.with(key, 0).with("met/" + kind.id(), today));
		befriend(player, kind, 3);
		int price = Goods.price(item) * number(wish) + 20;
		Valley.pay(player, price);
		chink(player);
		List<Component> lines = new ArrayList<>(List.of(Component.translatable("talk.woodland.want.thanks", price)));
		if (player.getRandom().nextInt(3) == 0) {
			ItemStack thanks = new ItemStack(Goods.present(player.getRandom()));
			lines.add(Component.translatable("talk.woodland.want.present", thanks.getHoverName()));
			Story.give(player, thanks);
		}
		say(player, guest, lines);
	}

	/** A wish as one number: the place in {@link #wishes()} times eight, and how many. */
	private static int wish(final ServerPlayer player, final GuestKind kind) {
		List<Item> all = wishes();
		List<Integer> could = new ArrayList<>(List.of(0, 1, 2, 3));
		Ledger valley = Valley.of(player.level());
		for (int i = WoodlandItems.MATERIALS.size(); i < all.size(); i++) {
			Species species = ((SpeciesItem) all.get(i)).species();
			if (valley.has("name/" + species.id()) && species.about(player.level())) {
				could.add(i);
			}
		}
		int which = could.get(player.getRandom().nextInt(could.size()));
		return which * 8 + (which < WoodlandItems.MATERIALS.size() ? 3 : 1) + (which < WoodlandItems.MATERIALS.size() ? kind.ordinal() % 3 : 0);
	}

	private static List<Item> wishes() {
		List<Item> all = new ArrayList<>(WoodlandItems.MATERIALS);
		all.addAll(WoodlandItems.SPECIES.values());
		return all;
	}

	private static Item wished(final int wish) {
		return wishes().get(wish / 8);
	}

	private static int number(final int wish) {
		return wish % 8;
	}

	/** Puts whatever somebody carries towards the next thing the valley is building. */
	private static void work(final ServerPlayer player, final GuestEntity guest) {
		MinecraftServer server = player.level().getServer();
		Work work = Work.next(Valley.of(server));
		if (work == null) {
			return;
		}
		boolean enough = true;
		List<Component> missing = new ArrayList<>();
		for (Map.Entry<Item, Integer> need : work.needs.entrySet()) {
			int brought = Valley.of(server).count(work.key(need.getKey()));
			int give = Math.min(need.getValue() - brought, player.getInventory().countItem(need.getKey()));
			if (give > 0) {
				take(player, need.getKey(), give);
				Valley.change(server, l -> l.with(work.key(need.getKey()), brought + give));
			}
			if (brought + give < need.getValue()) {
				enough = false;
				missing.add(Component.translatable("talk.woodland.work.need", new ItemStack(need.getKey()).getHoverName(), brought + give, need.getValue()));
			}
		}
		Component name = Component.translatable("work.woodland." + work.id());
		if (!enough) {
			List<Component> lines = new ArrayList<>(List.of(Component.translatable("talk.woodland.work.more", name)));
			lines.addAll(missing);
			say(player, guest, lines);
			return;
		}
		work.plan().build(server.overworld());
		Valley.change(server, l -> l.with("work/" + work.id()));
		for (GuestKind kind : GuestKind.values()) {
			befriend(player, kind, 1);
		}
		say(player, guest, List.of(Component.translatable("talk.woodland.work.done", name)));
	}

	public static void openShop(final ServerPlayer player) {
		Ledger person = Valley.of(player);
		List<Goods.Ware> wares = Goods.today(person, Almanac.day(player.level()), Store.stage(Valley.of(player.level())));
		for (Goods.Ware ware : wares) {
			Valley.change(player, l -> l.with("seen/" + Goods.id(ware.item())));
		}
		Show.to(player, Show.SHOP, "burr", List.of(), wares.stream().map(w -> Goods.id(w.item()) + " " + w.many() + " " + w.price()).toArray(String[]::new));
	}

	private static boolean atStall(final ServerPlayer player) {
		return near(player, "burr") != null;
	}

	private static void buy(final ServerPlayer player, final String id) {
		for (Goods.Ware ware : Goods.today(Valley.of(player), Almanac.day(player.level()), Store.stage(Valley.of(player.level())))) {
			if (atStall(player) && Goods.id(ware.item()).equals(id) && Valley.of(player).count(Valley.CHESTNUTS) >= ware.price()) {
				Valley.pay(player, -ware.price());
				Store.traded(player.level().getServer(), ware.price());
				Story.give(player, new ItemStack(ware.item(), ware.many()));
				chink(player);
				return;
			}
		}
	}

	/** The shopkeeper only buys what can be named: nobody would know what to write on the label otherwise. */
	private static void sell(final ServerPlayer player, final String id, final int many) {
		Item item = Goods.item(id);
		boolean sellable = Goods.price(item) > 0 && (!(item instanceof SpeciesItem species) || !Naming.unnamed(player.level(), species.species()));
		int sold = Math.min(many, player.getInventory().countItem(item));
		if (sellable && sold > 0 && atStall(player)) {
			take(player, item, sold);
			Valley.pay(player, Goods.price(item) * sold);
			Store.traded(player.level().getServer(), Goods.price(item) * sold);
			chink(player);
		}
	}

	public static void openStove(final ServerPlayer player) {
		Show.to(player, Show.STOVE, "", List.of());
	}

	public static void openBench(final ServerPlayer player) {
		Show.to(player, Show.BENCH, "", List.of());
	}

	private static void make(final ServerPlayer player, final String id, final int many) {
		make(player, id, many, Goods.RECIPES, WoodlandBlocks.WORKBENCH);
		make(player, id, many, Kitchen.DISHES, Furniture.of("tea_stove"));
	}

	/** Makes as many as asked for, or as there is enough for, if the place to do it is near. */
	private static void make(final ServerPlayer player, final String id, final int many, final List<Goods.Recipe> recipes, final Block at) {
		for (Goods.Recipe recipe : recipes) {
			if (Goods.id(recipe.result()).equals(id) && recipe.known(Valley.of(player))
				&& player.level().getBlockStates(player.getBoundingBox().inflate(6.0)).anyMatch(s -> s.is(at))) {
				int times = many;
				for (Map.Entry<Item, Integer> need : recipe.needs().entrySet()) {
					times = Math.min(times, player.getInventory().countItem(need.getKey()) / need.getValue());
				}
				if (times > 0) {
					for (Map.Entry<Item, Integer> need : recipe.needs().entrySet()) {
						take(player, need.getKey(), need.getValue() * times);
					}
					for (int left = recipe.many() * times; left > 0; left -= MOST) {
						Story.give(player, new ItemStack(recipe.result(), Math.min(left, MOST)));
					}
					SoundEvent done = recipes == Kitchen.DISHES ? SoundEvents.BREWING_STAND_BREW : SoundEvents.UI_STONECUTTER_TAKE_RESULT;
					player.level().playSound(null, player.blockPosition(), done, SoundSource.BLOCKS, 0.7F, 1.0F);
				}
				return;
			}
		}
	}

	static void take(final ServerPlayer player, final Item item, final int many) {
		player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), false, many, player.inventoryMenu.getCraftSlots());
	}

	static void chink(final ServerPlayer player) {
		player.level().playSound(null, player.blockPosition(), WoodlandSounds.CHESTNUT, SoundSource.PLAYERS, 0.7F, 1.0F);
	}

	/**
	 * In a free world whoever it belongs to may build with everything, and go back again; so may anybody with the right to
	 * change game modes, which a host gives friends by allowing commands. Somebody watching or on an adventure stays so.
	 */
	private static void creative(final ServerPlayer player) {
		boolean trusted = player.level().getServer().isSingleplayerOwner(player.nameAndId()) || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
		GameType now = player.gameMode();
		if (trusted && Valley.of(player.level()).has(Valley.FREE) && (now == GameType.SURVIVAL || now == GameType.CREATIVE)) {
			player.setGameMode(now == GameType.CREATIVE ? GameType.SURVIVAL : GameType.CREATIVE);
		}
	}
}
