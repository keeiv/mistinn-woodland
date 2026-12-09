package life.shizune.woodland.client;

import java.util.EnumMap;
import java.util.Map;
import life.shizune.woodland.guest.Piece;
import life.shizune.woodland.registry.WoodlandSounds;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.time.Almanac;
import life.shizune.woodland.time.Season;
import life.shizune.woodland.world.Isles;
import life.shizune.woodland.world.Places;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Which music the valley is in the mood for: by the hour, the weather and where somebody is. A piece that is playing is never cut short. */
public final class Tunes {
	private static final int SHORT = 1800;
	private static final int LONG = 4800;
	private static final Music TITLE = new Music(WoodlandSounds.MUSIC_TITLE, 20, 600, true);
	private static final Music DAWN = piece(WoodlandSounds.MUSIC_DAWN);
	private static final Music DAY = piece(WoodlandSounds.MUSIC_DAY);
	private static final Music EVENING = piece(WoodlandSounds.MUSIC_EVENING);
	private static final Music NIGHT = piece(WoodlandSounds.MUSIC_NIGHT);
	private static final Music RAIN = piece(WoodlandSounds.MUSIC_RAIN);
	private static final Music SNOW = piece(WoodlandSounds.MUSIC_SNOW);
	private static final Music ISLE = piece(WoodlandSounds.MUSIC_ISLE);
	private static final Music UNDER = piece(WoodlandSounds.MUSIC_UNDER);
	private static final Music HOME = piece(WoodlandSounds.MUSIC_HOME);

	/** What the shell gramophone plays: at once, and again and again. */
	private static final Map<Piece, Music> SHELL = new EnumMap<>(Map.of(
		Piece.DAWN, shell(DAWN), Piece.DAY, shell(DAY), Piece.EVENING, shell(EVENING), Piece.NIGHT, shell(NIGHT), Piece.RAIN, shell(RAIN),
		Piece.SNOW, shell(SNOW), Piece.ISLE, shell(ISLE), Piece.UNDER, shell(UNDER), Piece.TITLE, shell(TITLE), Piece.HOME, shell(HOME)));

	private Tunes() {
	}

	private static Music piece(final Holder<SoundEvent> sound) {
		return new Music(sound, SHORT, LONG, false);
	}

	private static Music shell(final Music music) {
		return new Music(music.sound(), 20, 60, true);
	}

	/** The music for this moment, in front of the title or in the valley; what the game chose itself anywhere else. */
	public static @Nullable Music now(final Minecraft minecraft, final @Nullable Music chosen) {
		LocalPlayer player = minecraft.player;
		if (player == null) {
			return chosen == Musics.MENU ? TITLE : chosen;
		}
		Level level = player.level();
		if (chosen == null || !chosen.sound().equals(WoodlandSounds.MUSIC_DAY)) {
			return chosen;
		}
		if (player.isUnderWater()) {
			return UNDER;
		}
		if (level.dimension() == Isles.ADRIFT) {
			return ISLE;
		}
		BlockPos at = player.blockPosition();
		if (at.closerThan(Places.COTTAGE.north(6), 13.0) && !level.canSeeSky(at)) {
			Piece on = Piece.on(Valley.of(level));
			return on == null ? HOME : SHELL.get(on);
		}
		if (level.isRaining()) {
			return Almanac.season(level) == Season.WINTER ? SNOW : RAIN;
		}
		double hour = Almanac.hour(level);
		if (Almanac.within("evening", hour)) {
			return EVENING;
		}
		if (Almanac.night(hour)) {
			return NIGHT;
		}
		return hour < 8.0 ? DAWN : Almanac.season(level) == Season.WINTER && Almanac.day(level) % 2 == 0 ? SNOW : DAY;
	}
}
