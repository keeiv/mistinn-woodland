package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.List;
import life.shizune.woodland.block.VerdigrisBellBlock;
import life.shizune.woodland.nature.Species;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.world.Places;
import life.shizune.woodland.world.Zone;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * The tale of the bell: it gets its heart back, it rings, it carries further with the words that return, and one
 * evening, when all eight notes of the old keeper's tune are there, somebody answers out of the fog.
 */
public final class Story {
	/** Words that must be back before the whole chord can be rung. */
	private static final int CHORD_WORDS = 30;
	/** Ticks between two notes of the chord. */
	private static final int BEAT = 24;

	/** What was chosen on the title screen for the world being made now. */
	private static volatile @Nullable Choice pending;
	/** Where the last evening stands, in ticks; zero when it is not being played. */
	private static int finale;

	/** How a new world is to be played. */
	public record Choice(boolean free, boolean ownClock) {
	}

	private Story() {
	}

	public static void choose(final @Nullable Choice choice) {
		pending = choice;
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			finale = 0;
			Choice choice = pending;
			pending = null;
			Valley.change(server, l -> {
				if (l.has("made")) {
					return l;
				}
				Ledger made = l.with("made").with("parts", 1);
				if (choice != null && choice.ownClock) {
					made = made.with(Valley.OWN_CLOCK);
				}
				return choice != null && choice.free ? made.with(Valley.FREE).with(Valley.HUNG).with(Valley.RUNG) : made;
			});
			Almanac.keep(server);
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> arrive(handler.player));
		ServerTickEvents.END_SERVER_TICK.register(Story::playFinale);
	}

	/** The first time somebody comes to the valley. */
	private static void arrive(final ServerPlayer player) {
		if (Valley.of(player).has("arrived")) {
			return;
		}
		Valley.change(player, l -> l.with("arrived"));
		Ledger valley = Valley.of(player.level());
		player.connection.teleport(Places.ARRIVAL.getX() + 0.5, Places.ARRIVAL.getY(), Places.ARRIVAL.getZ() + 0.5, 180.0F, 0.0F);
		if (valley.has(Valley.HUNG)) {
			player.getInventory().add(new ItemStack(WoodlandItems.REED_ROD));
			if (valley.has(Valley.FREE)) {
				player.level().setBlockAndUpdate(Places.BELL, player.level().getBlockState(Places.BELL).trySetValue(VerdigrisBellBlock.HEART, true));
				Valley.pay(player, 500);
			}
			tell(player, "arrive.late", 2);
		} else {
			player.getInventory().add(new ItemStack(WoodlandItems.BELL_HEART));
			tell(player, "arrive", 4);
		}
	}

	/** Lines told over the world: {@code tale.woodland.<id>.1} and on. */
	private static void tell(final ServerPlayer player, final String id, final int many) {
		Show.to(player, Show.TALE, id, lines(id, many));
	}

	static List<Component> lines(final String id, final int many) {
		List<Component> lines = new ArrayList<>();
		for (int i = 1; i <= many; i++) {
			lines.add(Component.translatable("tale.woodland." + id + "." + i));
		}
		return lines;
	}

	/** The bell's heart is hung where it belongs. */
	public static void hang(final ServerPlayer keeper, final BlockPos pos, final BlockState state) {
		ServerLevel level = keeper.level();
		level.setBlockAndUpdate(pos, state.setValue(VerdigrisBellBlock.HEART, true));
		level.playSound(null, pos, WoodlandSounds.BELL, SoundSource.BLOCKS, 0.25F, 1.6F);
		Valley.change(level.getServer(), l -> l.with(Valley.HUNG));
		tell(keeper, "hung", 2);
	}

	public static void ring(final ServerPlayer keeper, final BlockPos pos, final BlockState state) {
		ServerLevel level = keeper.level();
		MinecraftServer server = level.getServer();
		if (!state.getValue(VerdigrisBellBlock.HEART)) {
			keeper.sendSystemMessage(Component.translatable("message.woodland.bell.silent"), true);
			return;
		}
		toll(level, 1.0F);
		Ledger valley = Valley.of(server);
		if (!valley.has(Valley.RUNG)) {
			Valley.change(server, l -> l.with(Valley.RUNG));
			Almanac.keep(server);
			server.getPlayerList().getPlayers().forEach(p -> tell(p, "rung", 3));
			Show.all(server, Show.REACH, Zone.CLEARING.getSerializedName(), List.of());
			give(keeper, new ItemStack(WoodlandItems.REED_ROD));
		} else if (readyForChord(valley) && Rounds.teaHour(Almanac.hour(level)) && finale == 0) {
			finale = 1;
		} else {
			NightTea.ring(keeper);
		}
	}

	private static void toll(final ServerLevel level, final float pitch) {
		level.playSound(null, Places.BELL, WoodlandSounds.BELL, SoundSource.BLOCKS, 5.0F, pitch);
		level.sendParticles(ParticleTypes.END_ROD, Places.BELL.getX() + 0.5, Places.BELL.getY() + 0.4, Places.BELL.getZ() + 0.5, 20, 0.4, 0.4, 0.4, 0.05);
	}

	public static void give(final ServerPlayer player, final ItemStack stack) {
		if (!player.getInventory().add(stack)) {
			player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}

	/** A word is back: perhaps the bell carries further for it. */
	public static void wordReturned(final ServerPlayer writer, final Species species) {
		MinecraftServer server = writer.level().getServer();
		Ledger valley = Valley.of(server);
		if (valley.many("name/") == 1) {
			tell(writer, "first_word", 3);
		}
		int gate = Valley.nextGate(valley);
		if (!valley.has(Valley.FREE) && gate > 0 && valley.many("name/") >= gate) {
			int parts = Valley.parts(valley) + 1;
			Zone opened = Zone.values()[parts - 1];
			Valley.change(server, l -> l.with("parts", parts));
			toll(writer.level(), 1.0F);
			Show.all(server, Show.REACH, opened.getSerializedName(), List.of());
			server.getPlayerList().getPlayers().forEach(p -> tell(p, "chapter_" + opened.getSerializedName(), 3));
		}
	}

	/** Whether everything the last evening needs is there. */
	public static boolean readyForChord(final Ledger valley) {
		return !valley.has(Valley.HOME) && !valley.has(Valley.FREE) && valley.many("note/") >= GuestKind.notes() && valley.many("name/") >= CHORD_WORDS
			&& Valley.parts(valley) == Zone.values().length;
	}

	/** Each guest hums its note, then all of them at once, then the one that was missing comes out of the fog. */
	private static void playFinale(final MinecraftServer server) {
		if (finale == 0) {
			return;
		}
		finale++;
		int notes = GuestKind.notes();
		if (finale % BEAT == 0 && finale / BEAT <= notes) {
			GuestKind kind = GuestKind.values()[finale / BEAT - 1];
			hum(server, kind, 2.0F);
		} else if (finale == BEAT * (notes + 2)) {
			for (int i = 0; i < notes; i++) {
				hum(server, GuestKind.values()[i], 1.4F);
			}
			toll(server.overworld(), 1.0F);
		} else if (finale == BEAT * (notes + 5)) {
			// from far off, south, where the traveller came in
			server.overworld().playSound(null, Places.ARRIVAL, WoodlandSounds.HUM, SoundSource.NEUTRAL, 4.0F, GuestKind.HARMONY.pitch);
			server.getPlayerList().getPlayers().forEach(p -> tell(p, "answer", 8));
		} else if (finale == BEAT * (notes + 8)) {
			Valley.change(server, l -> l.with(Valley.HOME));
			finale = 0;
		}
	}

	private static void hum(final MinecraftServer server, final GuestKind kind, final float volume) {
		GuestEntity guest = Rounds.find(kind);
		if (guest == null) {
			server.overworld().playSound(null, Places.FIRE, WoodlandSounds.HUM, SoundSource.NEUTRAL, volume, kind.pitch);
			return;
		}
		guest.hum(volume);
		server.overworld().sendParticles(ParticleTypes.NOTE, guest.getX(), guest.getY() + 1.9, guest.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
	}
}
