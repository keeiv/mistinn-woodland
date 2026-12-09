package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.stream.IntStream;
import life.shizune.woodland.garden.FlowerBlock;
import life.shizune.woodland.garden.Hue;
import life.shizune.woodland.item.SpeciesItem;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.nature.WildEntity;
import life.shizune.woodland.registry.Furniture;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Keepsafe;
import life.shizune.woodland.world.ValleyShape;
import life.shizune.woodland.world.Zone;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Small wishes: told once, kept until they are met, never hurried, and changed for another when somebody would rather.
 * Each day may bring a new one from everybody. A wish is kept with the person it was told to, as its kind and one number.
 */
public final class Wishes {
	private static final int REWARD = 45;
	/** Furniture has to stand this near to where its owner spends the day. */
	private static final int ROUND_HOME = 7;
	private static final double GLINT = 30.0;
	/** What is to be shown, as one number: a species by its place, or from these on a colour of flower, or any hat. */
	private static final int COLOURS = 1000;
	private static final int HAT = 2000;

	private Wishes() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 0) {
				server.getPlayerList().getPlayers().forEach(Wishes::glint);
			}
		});
	}

	/** What somebody was asked for by a guest; null when there is nothing open between them. */
	public static @Nullable Wish open(final Ledger person, final GuestKind kind) {
		if (person.count("want/" + kind.id()) > 0) {
			return Wish.BRING;
		}
		int which = person.count("wish/" + kind.id());
		return which == 0 ? null : Wish.values()[which];
	}

	/** A short note of what was asked, for the notebook. */
	public static @Nullable Component note(final Ledger person, final GuestKind kind) {
		Wish wish = open(person, kind);
		if (wish == null) {
			return null;
		}
		int about = person.count("about/" + kind.id());
		String key = "wish.woodland." + wish.name().toLowerCase(Locale.ROOT);
		return switch (wish) {
			case BRING -> Component.translatable(key, number(person.count("want/" + kind.id())), name(wished(person.count("want/" + kind.id()))));
			case FIND -> Component.translatable(key, name(WoodlandItems.LOST.get(about)), part(person, kind));
			case HIDE -> Component.translatable(key);
			case SHOW -> Component.translatable(key, shown(about));
			case FURNISH -> Component.translatable(key, Furniture.of(kind.pieces.get(about)).getName());
			case PARCEL -> Component.translatable(key, Component.translatable("guest.woodland." + GuestKind.values()[about].id()));
		};
	}

	/** Somebody asks whether there is anything to do, or comes back with it. */
	public static void ask(final ServerPlayer player, final GuestEntity guest) {
		GuestKind kind = guest.kind();
		Ledger person = Valley.of(player);
		Wish wish = open(person, kind);
		if (wish != null) {
			if (!met(player, guest, wish)) {
				wait(player, guest, wish);
			}
		} else if (person.count("met/" + kind.id()) == Almanac.day(player.level()) + 1) {
			Errands.say(player, guest, List.of(Component.translatable("talk.woodland.want.none")));
		} else {
			tell(player, guest);
		}
	}

	/** Something else, then, tomorrow. */
	public static void other(final ServerPlayer player, final GuestEntity guest) {
		if (open(Valley.of(player), guest.kind()) != null) {
			close(player, guest.kind());
			Errands.say(player, guest, List.of(Component.translatable("talk.woodland.want.other")));
		}
	}

	private static void close(final ServerPlayer player, final GuestKind kind) {
		String id = kind.id();
		if (open(Valley.of(player), kind) == Wish.PARCEL) {
			Errands.take(player, WoodlandItems.PARCEL, 1);
		}
		Valley.change(player, l -> l.with("want/" + id, 0).with("wish/" + id, 0).with("about/" + id, 0).with("spot/" + id, 0).with("met/" + id, Almanac.day(player.level()) + 1));
	}

	/** Comes up with something, a different kind from the last one if there is any. */
	private static void tell(final ServerPlayer player, final GuestEntity guest) {
		GuestKind kind = guest.kind();
		RandomSource random = player.getRandom();
		List<Wish> could = new ArrayList<>(kind.wishes);
		could.add(Wish.BRING);
		could.remove(Wish.values()[Valley.of(player).count("lastwish/" + kind.id())]);
		Collections.shuffle(could, new Random(random.nextLong()));
		// there is always this to fall back on
		could.add(Wish.BRING);
		for (Wish wish : could) {
			int about = about(player, kind, wish);
			if (about < 0) {
				continue;
			}
			Valley.change(player, l -> l.with("lastwish/" + kind.id(), wish.ordinal()).with(wish == Wish.BRING ? "want/" + kind.id() : "wish/" + kind.id(), wish == Wish.BRING ? about : wish.ordinal())
				.with("about/" + kind.id(), wish == Wish.BRING ? 0 : about));
			if (wish == Wish.PARCEL) {
				Story.give(player, new ItemStack(WoodlandItems.PARCEL));
			} else if (wish == Wish.FURNISH) {
				Story.give(player, new ItemStack(Furniture.of(kind.pieces.get(about))));
			}
			Component line = Component.translatable("talk.woodland." + kind.id() + "." + wish.name().toLowerCase(Locale.ROOT), things(player, kind, wish));
			Errands.say(player, guest, List.of(line), wish == Wish.HIDE ? new String[] {"hide"} : new String[0]);
			return;
		}
	}

	/** What goes into the line it is told with. */
	private static Object[] things(final ServerPlayer player, final GuestKind kind, final Wish wish) {
		Ledger person = Valley.of(player);
		int about = person.count("about/" + kind.id());
		return switch (wish) {
			case BRING -> new Object[] {number(person.count("want/" + kind.id())), name(wished(person.count("want/" + kind.id())))};
			case FIND -> new Object[] {name(WoodlandItems.LOST.get(about)), part(person, kind)};
			case HIDE -> new Object[0];
			case SHOW -> new Object[] {shown(about)};
			case FURNISH -> new Object[] {Furniture.of(kind.pieces.get(about)).getName()};
			case PARCEL -> new Object[] {Component.translatable("guest.woodland." + GuestKind.values()[about].id())};
		};
	}

	/** The number that says what exactly is wished for; below zero if there is nothing of that kind to ask now. */
	private static int about(final ServerPlayer player, final GuestKind kind, final Wish wish) {
		RandomSource random = player.getRandom();
		ServerLevel level = player.level();
		Ledger valley = Valley.of(level);
		return switch (wish) {
			case BRING -> bring(player, kind);
			case FIND -> {
				int spot = lose(valley, random);
				if (spot > 0) {
					Valley.change(player, l -> l.with("spot/" + kind.id(), spot));
				}
				yield spot > 0 ? random.nextInt(WoodlandItems.LOST.size()) : -1;
			}
			case HIDE -> Hiding.light(level) ? 0 : -1;
			case SHOW -> {
				List<Integer> could = new ArrayList<>(List.of(HAT, COLOURS + random.nextInt(Hue.values().length - 1)));
				List<Species> all = List.copyOf(Species.all());
				for (int i = 0; i < all.size(); i++) {
					if (all.get(i).zone() != null && valley.has("name/" + all.get(i).id()) && all.get(i).about(level)) {
						could.add(i);
					}
				}
				yield could.get(random.nextInt(could.size()));
			}
			case FURNISH -> {
				List<Integer> could = IntStream.range(0, kind.pieces.size()).filter(i -> !stands(level, kind, i)).boxed().toList();
				yield could.isEmpty() ? -1 : could.get(random.nextInt(could.size()));
			}
			case PARCEL -> {
				List<GuestKind> could = Arrays.stream(GuestKind.values()).filter(k -> k != kind && k.here(valley)).toList();
				yield could.isEmpty() ? -1 : could.get(random.nextInt(could.size())).ordinal();
			}
		};
	}

	/** Whether what was asked for is done; if so it is thanked for. */
	private static boolean met(final ServerPlayer player, final GuestEntity guest, final Wish wish) {
		GuestKind kind = guest.kind();
		Ledger person = Valley.of(player);
		int about = person.count("about/" + kind.id());
		switch (wish) {
			case BRING -> {
				int want = person.count("want/" + kind.id());
				Item item = wished(want);
				if (player.getInventory().countItem(item) < number(want)) {
					return false;
				}
				Errands.take(player, item, number(want));
				thank(player, guest, "talk.woodland.want.thanks", Goods.price(item) * number(want) + 20);
			}
			case FIND -> {
				Item lost = WoodlandItems.LOST.get(about);
				if (player.getInventory().countItem(lost) == 0) {
					return false;
				}
				Errands.take(player, lost, 1);
				thank(player, guest, "talk.woodland." + kind.id() + ".found", REWARD);
			}
			case SHOW -> {
				if (!carries(player, about)) {
					return false;
				}
				thank(player, guest, "talk.woodland." + kind.id() + ".shown", REWARD);
			}
			case FURNISH -> {
				if (!stands(player.level(), kind, about)) {
					return false;
				}
				thank(player, guest, "talk.woodland." + kind.id() + ".furnished", REWARD);
			}
			default -> {
				// these two are met elsewhere
				return false;
			}
		}
		return true;
	}

	/** It says what it was again, and where to look; whoever would rather do something else may say so. */
	private static void wait(final ServerPlayer player, final GuestEntity guest, final Wish wish) {
		GuestKind kind = guest.kind();
		if (wish == Wish.HIDE) {
			Errands.say(player, guest, List.of(Component.translatable("talk.woodland." + kind.id() + ".hide")), "hide", "other");
			return;
		}
		List<Component> lines = new ArrayList<>(List.of(Component.translatable("talk.woodland.want.wait." + wish.name().toLowerCase(Locale.ROOT), things(player, kind, wish))));
		if (wish == Wish.FIND) {
			Vec3 spot = spot(Valley.of(player).count("spot/" + kind.id()));
			int way = Math.floorMod((int) Math.round(Math.atan2(spot.x - guest.getX(), guest.getZ() - spot.z) / (Math.PI / 4.0)), 8);
			int far = (int) (Math.round(Math.hypot(spot.x - guest.getX(), spot.z - guest.getZ()) / 10.0) * 10);
			lines.add(Component.translatable("talk.woodland.want.way", Component.translatable("way.woodland." + way), Math.max(far, 10)));
		}
		Errands.say(player, guest, lines, "other");
	}

	static void thank(final ServerPlayer player, final GuestEntity guest, final String line, final int chestnuts) {
		close(player, guest.kind());
		List<Component> lines = new ArrayList<>(List.of(Component.translatable(line, chestnuts)));
		if (!line.endsWith("thanks")) {
			lines.add(Component.translatable("talk.woodland.want.pay", chestnuts));
		}
		reward(player, guest, lines, chestnuts);
	}

	private static void reward(final ServerPlayer player, final GuestEntity guest, final List<Component> lines, final int chestnuts) {
		Errands.befriend(player, guest.kind(), 3);
		Valley.change(player, l -> l.with("errands", l.count("errands") + 1));
		Valley.pay(player, chestnuts);
		Errands.chink(player);
		if (player.getRandom().nextInt(3) == 0) {
			ItemStack thanks = new ItemStack(Goods.present(player.getRandom()));
			lines.add(Component.translatable("talk.woodland.want.present", thanks.getHoverName()));
			Story.give(player, thanks);
		}
		Errands.say(player, guest, lines);
	}

	/** Hands over a parcel if somebody carries one for this guest. */
	static boolean deliver(final ServerPlayer player, final GuestEntity guest) {
		Ledger person = Valley.of(player);
		for (GuestKind from : GuestKind.values()) {
			if (open(person, from) == Wish.PARCEL && person.count("about/" + from.id()) == guest.kind().ordinal() && player.getInventory().countItem(WoodlandItems.PARCEL) > 0) {
				close(player, from);
				Errands.befriend(player, from, 2);
				guest.hum(0.8F);
				Component sender = Component.translatable("guest.woodland." + from.id());
				reward(player, guest, new ArrayList<>(List.of(Component.translatable("talk.woodland." + guest.kind().id() + ".parcel_got", sender),
					Component.translatable("talk.woodland.want.parcel_share", REWARD))), REWARD);
				return true;
			}
		}
		return false;
	}

	/** A wish to keep something, as one number: the place in {@link #wishes()} times eight, and how many. */
	private static int bring(final ServerPlayer player, final GuestKind kind) {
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
		return which * 8 + (which < WoodlandItems.MATERIALS.size() ? 3 + kind.ordinal() % 3 : 1);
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

	private static Component name(final Item item) {
		return new ItemStack(item).getHoverName();
	}

	private static Component shown(final int about) {
		if (about >= HAT) {
			return Component.translatable("show.woodland.hat");
		}
		return about >= COLOURS ? Component.translatable("show.woodland." + Hue.values()[about - COLOURS].id()) : name(List.copyOf(WoodlandItems.SPECIES.values()).get(about));
	}

	private static boolean carries(final ServerPlayer player, final int about) {
		if (about >= HAT) {
			return WoodlandItems.HATS.containsValue(player.getItemBySlot(EquipmentSlot.HEAD).getItem());
		}
		if (about >= COLOURS) {
			return player.getInventory().contains(s -> s.getItem() instanceof BlockItem block && block.getBlock() instanceof FlowerBlock flower && flower.hue() == Hue.values()[about - COLOURS]);
		}
		return player.getInventory().countItem(List.copyOf(WoodlandItems.SPECIES.values()).get(about)) > 0;
	}

	/** Whether one of a guest's pieces has been set up where it lives. */
	private static boolean stands(final ServerLevel level, final GuestKind kind, final int piece) {
		BlockPos home = Rounds.home(kind, Valley.of(level));
		Block block = Furniture.of(kind.pieces.get(piece));
		return BlockPos.betweenClosedStream(home.offset(-ROUND_HOME, -2, -ROUND_HOME), home.offset(ROUND_HOME, 4, ROUND_HOME))
			.anyMatch(p -> level.getBlockState(p).is(block) && Keepsafe.placed(level, p));
	}

	/** Somewhere dry and level in the parts that are open, as one number; zero if luck would not have it. */
	private static int lose(final Ledger valley, final RandomSource random) {
		for (int tries = 0; tries < 80; tries++) {
			Zone zone = Zone.values()[random.nextInt(Math.clamp(Valley.parts(valley), 1, Zone.values().length))];
			double turn = random.nextDouble() * Mth.TWO_PI;
			double far = Math.sqrt(random.nextDouble()) * (zone.radius - 8);
			int x = Mth.floor(zone.x + Math.cos(turn) * far);
			int z = Mth.floor(zone.z + Math.sin(turn) * far);
			int ground = ValleyShape.ground(x, z);
			if (ground >= ValleyShape.WATER && ground <= ValleyShape.GROUND + 5 && Math.hypot(x, z) > 14.0) {
				return (x + 512) * 1024 + z + 512;
			}
		}
		return 0;
	}

	private static Vec3 spot(final int packed) {
		return new Vec3(packed / 1024 - 512 + 0.5, 0.0, packed % 1024 - 512 + 0.5);
	}

	private static Component part(final Ledger person, final GuestKind kind) {
		Vec3 spot = spot(person.count("spot/" + kind.id()));
		return Component.translatable("place.woodland." + Zone.at(spot.x, spot.z).getSerializedName());
	}

	/** What somebody is looking for lies there once they come near, and catches the light for them alone. */
	private static void glint(final ServerPlayer player) {
		Ledger person = Valley.of(player);
		for (GuestKind kind : GuestKind.values()) {
			if (person.count("wish/" + kind.id()) != Wish.FIND.ordinal()) {
				continue;
			}
			Item lost = WoodlandItems.LOST.get(person.count("about/" + kind.id()));
			Vec3 spot = spot(person.count("spot/" + kind.id()));
			if (Math.hypot(player.getX() - spot.x, player.getZ() - spot.z) > GLINT || player.getInventory().countItem(lost) > 0) {
				continue;
			}
			ServerLevel level = player.level();
			WildEntity lying = level.getEntitiesOfClass(WildEntity.class, new AABB(spot, spot).inflate(6.0, 200.0, 6.0), w -> w.item().is(lost)).stream().findFirst().orElse(null);
			if (lying == null) {
				Vec3 clear = clear(level, spot);
				lying = WildEntity.material(level, new ItemStack(lost), clear);
				level.addFreshEntity(lying);
			}
			level.sendParticles(player, ParticleTypes.END_ROD, false, false, lying.getX(), lying.getY() + 0.9, lying.getZ(), 2, 0.12, 0.35, 0.12, 0.005);
		}
	}

	/** The spot itself, or the nearest beside it that nothing stands on. */
	private static Vec3 clear(final ServerLevel level, final Vec3 spot) {
		for (BlockPos near : BlockPos.spiralAround(BlockPos.containing(spot), 5, Direction.EAST, Direction.SOUTH)) {
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near.getX(), near.getZ());
			if (y == ValleyShape.ground(near.getX(), near.getZ()) + 1 && level.getFluidState(near.atY(y - 1)).isEmpty()) {
				return new Vec3(near.getX() + 0.5, y, near.getZ() + 0.5);
			}
		}
		return spot.add(0.0, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(spot.x), Mth.floor(spot.z)), 0.0);
	}
}
