package life.shizune.woodland.guest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import life.shizune.woodland.garden.FlowerBlock;
import life.shizune.woodland.net.Show;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Music with the drummer: it plays a few notes, one gives them back, and it plays a few more. One new song a day until
 * all are known. What is played on the flute goes out to everybody near, and the six notes of a song do something.
 */
public final class Music {
	/** How high each pad sounds, against the sample. */
	public static final float[] PITCHES = {0.84F, 0.943F, 1.058F, 1.259F, 1.413F};
	private static final int LENGTH = 6;
	private static final double EARSHOT = 20.0;
	private static final int ROUND = 7;
	private static final int REST = 20 * 30;
	/** What it says when there is nothing new to learn. */
	private static final int AGAIN = 8;
	private static final Vec3 DOOR = new Vec3(17.5, 66.0, -2.5);

	private static final Map<UUID, StringBuilder> PLAYED = new HashMap<>();
	private static final Map<UUID, String> LESSONS = new HashMap<>();
	private static int weather;

	private Music() {
	}

	static void init() {
		BellTune.init();
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			PLAYED.clear();
			LESSONS.clear();
			weather = 0;
		});
	}

	/** The drummer begins: a song not yet known, once a day, or else whatever comes to mind. */
	static void lesson(final ServerPlayer player) {
		Ledger person = Valley.of(player);
		Song song = person.count("songday") == Almanac.day(player.level()) + 1 ? null : Song.next(person);
		String notes = song != null ? song.notes : IntStream.range(0, LENGTH).mapToObj(i -> String.valueOf(player.getRandom().nextInt(PITCHES.length))).collect(Collectors.joining());
		LESSONS.put(player.getUUID(), song == null ? "" : song.id());
		Show.to(player, Show.TUNE, song == null ? "" : song.id(), List.of(), notes);
	}

	/** All of it has been given back. */
	static void learned(final ServerPlayer player, final GuestEntity guest) {
		String lesson = LESSONS.remove(player.getUUID());
		if (lesson == null) {
			return;
		}
		int today = Almanac.day(player.level()) + 1;
		List<Component> lines = new ArrayList<>();
		Piece piece = null;
		if (Valley.of(player).count("tuneday") != today) {
			Valley.change(player, l -> l.with("tuneday", today));
			Errands.befriend(player, guest.kind(), 2);
			piece = Piece.next(Valley.of(player));
		}
		Component handed = piece == null ? null : Component.translatable("talk.woodland.piece", piece.title());
		if (piece != null) {
			String mark = "piece/" + piece.id();
			Valley.change(player, l -> l.with(mark));
		}
		guest.hum(1.2F);
		if (lesson.isEmpty()) {
			Ledger person = Valley.of(player);
			Valley.change(player, l -> l.with("tunes", l.count("tunes") + 1));
			lines.add(Component.translatable("talk.woodland.tune.again." + (person.count("tunes") % AGAIN + 1)));
			if (handed != null) {
				lines.add(handed);
			}
			Errands.say(player, guest, lines);
			return;
		}
		boolean first = Valley.of(player).many("song/") == 0;
		Valley.change(player, l -> l.with("song/" + lesson).with("songday", today));
		lines.add(Component.translatable("talk.woodland.tune.learned", Component.translatable("song.woodland." + lesson)));
		lines.add(Component.translatable("song.woodland." + lesson + ".about"));
		if (first) {
			Story.give(player, new ItemStack(WoodlandItems.FLUTE));
			lines.add(Component.translatable("talk.woodland.tune.flute"));
		}
		if (handed != null) {
			lines.add(handed);
		}
		if (Song.next(Valley.of(player)) == null) {
			Story.give(player, new ItemStack(WoodlandItems.MEDALS.get("medal_drum")));
			lines.add(Component.translatable("talk.woodland.tune.all"));
		}
		Errands.say(player, guest, lines);
	}

	/** One note on the flute. */
	static void note(final ServerPlayer player, final int pad) {
		if (pad >= PITCHES.length || !player.isHolding(WoodlandItems.FLUTE)) {
			return;
		}
		ServerLevel level = player.level();
		level.playSound(player, player.getX(), player.getEyeY(), player.getZ(), WoodlandSounds.FLUTE, SoundSource.PLAYERS, 0.8F, PITCHES[pad]);
		level.sendParticles(ParticleTypes.NOTE, player.getX(), player.getEyeY() + 0.6, player.getZ(), 0, pad / 5.0, 0.0, 0.0, 1.0);
		StringBuilder played = PLAYED.computeIfAbsent(player.getUUID(), id -> new StringBuilder());
		played.append(pad);
		if (played.length() > LENGTH) {
			played.deleteCharAt(0);
		}
		for (Song song : Song.values()) {
			if (song.notes.contentEquals(played) && song.known(Valley.of(player))) {
				played.setLength(0);
				player.sendOverlayMessage(Component.translatable("message.woodland.song", Component.translatable("song.woodland." + song.id())));
				Valley.change(player, l -> l.with("songs", l.count("songs") + 1));
				play(player, level, song);
			}
		}
	}

	private static void play(final ServerPlayer player, final ServerLevel level, final Song song) {
		switch (song) {
			case GREET -> {
				for (GuestKind kind : GuestKind.values()) {
					GuestEntity guest = Rounds.find(kind);
					if (guest != null && !guest.dozing() && guest.distanceTo(player) < EARSHOT) {
						guest.listen(player);
						guest.hum(1.0F);
						level.sendParticles(ParticleTypes.NOTE, guest.getX(), guest.getEyeY() + 0.7, guest.getZ(), 3, 0.3, 0.1, 0.3, 1.0);
					}
				}
			}
			case RAIN -> weather(player, true);
			case CLEAR -> weather(player, false);
			case BLOOM -> {
				for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-ROUND, -2, -ROUND), player.blockPosition().offset(ROUND, 3, ROUND))) {
					BlockState state = level.getBlockState(pos);
					if (state.hasProperty(FlowerBlock.WATERED)) {
						level.setBlockAndUpdate(pos, state.setValue(FlowerBlock.WATERED, true));
						level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 2, 0.3, 0.2, 0.3, 0.0);
					}
				}
			}
			case GLOW -> level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.5, player.getZ(), 90, 6.0, 1.6, 6.0, 0.01);
			case HOME -> {
				if (!Valley.of(level).has(Valley.RUNG)) {
					return;
				}
				level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.8, player.getZ(), 24, 0.4, 0.6, 0.4, 0.02);
				player.stopRiding();
				ServerLevel valley = level.getServer().overworld();
				player.teleportTo(valley, DOOR.x, DOOR.y, DOOR.z, Set.of(), 180.0F, 0.0F, true);
				valley.sendParticles(ParticleTypes.CLOUD, DOOR.x, DOOR.y + 0.8, DOOR.z, 24, 0.4, 0.6, 0.4, 0.02);
			}
		}
	}

	/** The sky needs a little while between one wish and the next. */
	private static void weather(final ServerPlayer player, final boolean rain) {
		MinecraftServer server = player.level().getServer();
		if (server.getTickCount() < weather) {
			player.sendOverlayMessage(Component.translatable("message.woodland.song.sky"));
			return;
		}
		weather = server.getTickCount() + REST;
		int lasts = Almanac.DAY / 2;
		server.setWeatherParameters(rain ? 0 : lasts, rain ? lasts : 0, rain, false);
	}
}
