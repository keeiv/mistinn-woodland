package life.shizune.woodland.guest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandEntities;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Isles;
import life.shizune.woodland.world.Renewal;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 霧團子. When the fog draws back, scraps of it stay behind, and one of them waits at the cottage's door for somebody who
 * has something sweet. After that it goes where they go, or keeps the house. It is the one thing in the valley whose
 * name nobody has forgotten, because it never had one: whoever it follows gives it one.
 */
public final class Mistlings {
	/** It is somebody's. */
	public static final String OURS = "mistling";
	/** It keeps the house instead of coming along. */
	public static final String STAYS = "mistling/stays";
	/** What colour it has from the last thing it ate. */
	public static final String TINT = "mistling/tint";
	/** The colours, in the order {@link #tint} gives them. */
	public static final List<Integer> TINTS = List.of(0xFFFFFF, 0xFFE3B8, 0xFFD0D6, 0xD3F0C2, 0xC6DEFF, 0xE4D2FF, 0xFFF3A8, 0xBFEFE4);
	private static final String NAME = "mistname/";
	private static final int LONGEST = 16;
	/** Words that are back before one is seen. */
	private static final int WORDS = 6;
	/** Beside the cottage's step. */
	private static final Vec3 DOOR = new Vec3(19.5, 66.0, -7.5);
	private static final double NEAR = 40.0;

	private static final Map<UUID, MistlingEntity> OUT = new HashMap<>();

	private Mistlings() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> OUT.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 10 && Renewal.valley(server)) {
				server.getPlayerList().getPlayers().forEach(Mistlings::send);
			}
		});
	}

	/** The one that is somebody's, or would like to be, if it is out in the world. */
	public static @Nullable MistlingEntity find(final Player player) {
		MistlingEntity out = OUT.get(player.getUUID());
		return out == null || out.isRemoved() ? null : out;
	}

	/** What somebody calls theirs; empty while it has no name. */
	public static String name(final Ledger person) {
		return person.marks().stream().filter(m -> m.startsWith(NAME)).findFirst().map(m -> m.substring(NAME.length())).orElse("");
	}

	/** Where it would be when it is not going along: by the door, or on the rug inside once it lives there. */
	static Vec3 place(final Ledger person) {
		return person.has(OURS) ? new Vec3(16.5, 67.6, -12.5) : DOOR;
	}

	private static void send(final ServerPlayer player) {
		Ledger person = Valley.of(player);
		ServerLevel level = player.level();
		MistlingEntity out = find(player);
		boolean about = !player.isSpectator() && (level == level.getServer().overworld() || Isles.here(level) && !person.has(STAYS)) && (person.has(OURS)
			|| Valley.of(level).many("name/") >= WORDS && Valley.of(level).has(Valley.RUNG));
		if (!about) {
			if (out != null) {
				out.discard();
			}
			return;
		}
		boolean along = person.has(OURS) && !person.has(STAYS);
		Vec3 at = along ? player.position().add(0.0, 1.0, 0.0) : place(person);
		if (out == null && at.distanceTo(player.position()) < NEAR) {
			MistlingEntity made = new MistlingEntity(WoodlandEntities.MISTLING, level);
			made.follow(player);
			made.snapTo(at.x, at.y, at.z, player.getYRot(), 0.0F);
			if (level.addFreshEntity(made)) {
				OUT.put(player.getUUID(), made);
			}
		} else if (out != null && out.level() != level) {
			out.discard();
		}
	}

	/** Somebody reaches out to one. */
	static void touched(final ServerPlayer player, final MistlingEntity mistling, final ItemStack held) {
		Ledger person = Valley.of(player);
		if (!mistling.follows(player)) {
			mistling.cheer(1.2F, 2);
			return;
		}
		if (!person.has(OURS)) {
			if (!held.is(WoodlandItems.MIST_CANDY)) {
				mistling.cheer(0.8F, 0);
				player.sendSystemMessage(Component.translatable("message.woodland.mistling.shy"), true);
				return;
			}
			held.consume(1, player);
			Valley.change(player, l -> l.with(OURS));
			mistling.cheer(1.4F, 8);
			Show.to(player, Show.TALE, "", List.of(Component.translatable("tale.woodland.mistling.1"),
				Component.translatable("tale.woodland.mistling.2"), Component.translatable("tale.woodland.mistling.3")));
			return;
		}
		if (player.isSecondaryUseActive() || name(person).isEmpty()) {
			Show.to(player, Show.MISTLING, "", List.of());
			return;
		}
		int tint = tint(held);
		if (tint >= 0) {
			held.consume(1, player);
			Valley.change(player, l -> l.with(TINT, tint));
			mistling.look(Valley.of(player));
			mistling.cheer(1.5F, 6);
			player.level().playSound(null, mistling.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 0.4F, 1.7F);
			player.sendSystemMessage(Component.translatable("message.woodland.mistling.ate", name(person)), true);
			return;
		}
		mistling.cheer(1.1F, 4);
		int today = Almanac.day(player.level()) + 1;
		if (person.count("mistday") != today) {
			Valley.change(player, l -> l.with("mistday", today));
			ItemStack found = new ItemStack(WoodlandItems.MATERIALS.get(player.getRandom().nextInt(WoodlandItems.MATERIALS.size())), 2 + player.getRandom().nextInt(3));
			player.sendSystemMessage(Component.translatable("message.woodland.mistling.found", name(person), found.getHoverName()), true);
			Story.give(player, found);
		} else {
			player.sendSystemMessage(Component.translatable("message.woodland.mistling.pet." + (1 + player.getRandom().nextInt(5)), name(person)), true);
		}
	}

	/** The colour something eaten gives; below zero for what it does not eat. Fog candy makes it plain fog again. */
	private static int tint(final ItemStack food) {
		if (food.is(WoodlandItems.MIST_CANDY)) {
			return 0;
		}
		int crop = List.copyOf(WoodlandItems.CROPS.values()).indexOf(food.getItem());
		int dish = List.copyOf(WoodlandItems.DISHES.values()).indexOf(food.getItem());
		return crop >= 0 || dish >= 0 ? 1 + Math.max(crop, dish) % (TINTS.size() - 1) : -1;
	}

	/** What its screen asks for: a name, or whether it comes along. */
	static void answer(final ServerPlayer player, final String what, final String about) {
		Ledger person = Valley.of(player);
		if (!person.has(OURS)) {
			return;
		}
		if (what.equals("miststay")) {
			Valley.change(player, l -> l.has(STAYS) ? l.without(STAYS) : l.with(STAYS));
			return;
		}
		String name = StringUtil.filterText(about).strip();
		if (name.isEmpty() || name.codePointCount(0, name.length()) > LONGEST) {
			return;
		}
		boolean first = name(person).isEmpty();
		Valley.change(player, l -> l.without(NAME + name(l)).with(NAME + name));
		MistlingEntity out = find(player);
		if (out != null) {
			out.look(Valley.of(player));
			out.cheer(1.3F, 8);
		}
		if (first) {
			player.level().playSound(null, player.blockPosition(), WoodlandSounds.WORD, SoundSource.NEUTRAL, 0.7F, 1.3F);
			Show.to(player, Show.TALE, "", List.of(Component.translatable("tale.woodland.mistname", name)));
		}
	}
}
