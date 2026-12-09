package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.List;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The evening at the fire. Everybody comes whether the bell rings or not; ringing it starts the tale. The tea somebody
 * brought decides what the tale is about, and a good tale lends an hour: tomorrow one visitor comes by that has no
 * business here at this time of year.
 */
public final class NightTea {
	/** Tales in the language files, four lines each. */
	static final int TALES = 12;

	private NightTea() {
	}

	/** The bell is rung on an ordinary day. */
	static void ring(final ServerPlayer keeper) {
		if (Evenings.begin(keeper)) {
			return;
		}
		ServerLevel level = keeper.level();
		MinecraftServer server = level.getServer();
		Ledger valley = Valley.of(server);
		int today = Almanac.day(level) + 1;
		// the first evening does not wait for the hour: by the wall clock it might be days away
		boolean first = valley.count("tales") == 0 && valley.many("name/") > 0;
		if (!Rounds.teaHour(Almanac.hour(level)) && !first) {
			keeper.sendSystemMessage(Component.translatable("message.woodland.bell.day"), true);
			return;
		}
		if (valley.count("teaday") == today) {
			keeper.sendSystemMessage(Component.translatable("message.woodland.bell.told"), true);
			return;
		}
		Item tea = pour(keeper);
		int tale = valley.count("tales") % TALES + 1;
		int lent = lend(level, tea);
		Valley.change(server, l -> l.with("teaday", today).with("tales", l.count("tales") + 1).with("lent", lent).with("lentday", today));
		List<Component> lines = new ArrayList<>(Story.lines("tea_" + tale, 4));
		lines.add(Component.translatable(tea == null ? "message.woodland.tea.none" : "message.woodland.tea.poured",
			tea == null ? Component.empty() : new ItemStack(tea).getHoverName()));
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Show.to(player, Show.TALE, "tea", lines);
			for (GuestKind kind : GuestKind.values()) {
				if (kind.here(valley)) {
					Errands.befriend(player, kind, tea == null ? 1 : 2);
				}
			}
		}
	}

	/** Takes one tea out of the pouch: the one in hand if it is one. */
	private static @org.jspecify.annotations.Nullable Item pour(final ServerPlayer keeper) {
		ItemStack held = keeper.getMainHandItem();
		if (WoodlandItems.TEAS.contains(held.getItem())) {
			Item tea = held.getItem();
			held.shrink(1);
			return tea;
		}
		for (ItemStack stack : keeper.getInventory().getNonEquipmentItems()) {
			if (WoodlandItems.TEAS.contains(stack.getItem())) {
				Item tea = stack.getItem();
				stack.shrink(1);
				return tea;
			}
		}
		return null;
	}

	/** Tomorrow's visitor, as its place in the list: something unnamed and out of season, of the kind the tea calls. */
	private static int lend(final ServerLevel level, final @org.jspecify.annotations.Nullable Item tea) {
		if (tea == null) {
			return 0;
		}
		String name = BuiltInRegistries.ITEM.getKey(tea).getPath();
		Ledger valley = Valley.of(level);
		List<Integer> could = new ArrayList<>();
		int index = 0;
		for (Species species : Species.all()) {
			index++;
			boolean called = switch (name) {
				case "reed_tea" -> species.kind() == Species.Kind.FISH;
				case "plum_tea" -> species.kind() == Species.Kind.INSECT;
				case "pine_tea" -> species.kind() == Species.Kind.FIND;
				default -> true;
			};
			if (called && species.zone() != null && species.zone().ordinal() < Valley.parts(valley) && !valley.has("name/" + species.id()) && !species.inSeason(Almanac.season(level))) {
				could.add(index);
			}
		}
		return could.isEmpty() ? 0 : could.get(level.getRandom().nextInt(could.size()));
	}
}
