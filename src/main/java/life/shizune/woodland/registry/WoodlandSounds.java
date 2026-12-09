package life.shizune.woodland.registry;

import life.shizune.woodland.Woodland;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The mod's sound events; the ids match assets/woodland/sounds.json, the sources are listed in CREDITS.md. */
public final class WoodlandSounds {
	/** The bell, with its heart. */
	public static final SoundEvent BELL = register("block.bell.ring");
	/** A word comes back. */
	public static final SoundEvent WORD = register("word.returns");
	/** One note of the keeper's tune, hummed; its pitch is the guest's own. */
	public static final SoundEvent HUM = register("guest.hum");
	/** One note of a reed flute. */
	public static final SoundEvent FLUTE = register("flute");
	public static final SoundEvent PAGE = register("page.turn");
	public static final SoundEvent CHESTNUT = register("chestnut.count");
	/** The keeper's tune out of a small box. */
	public static final SoundEvent MUSIC_BOX = register("block.music_box");
	/** Rain, as a drum remembers it. */
	public static final SoundEvent RAIN_DRUM = register("block.rain_drum");
	public static final Holder<SoundEvent> MUSIC_DAY = registerHolder("music.day");
	public static final Holder<SoundEvent> MUSIC_NIGHT = registerHolder("music.night");
	public static final Holder<SoundEvent> MUSIC_TITLE = registerHolder("music.title");
	public static final Holder<SoundEvent> MUSIC_DAWN = registerHolder("music.dawn");
	public static final Holder<SoundEvent> MUSIC_EVENING = registerHolder("music.evening");
	public static final Holder<SoundEvent> MUSIC_RAIN = registerHolder("music.rain");
	public static final Holder<SoundEvent> MUSIC_SNOW = registerHolder("music.snow");
	public static final Holder<SoundEvent> MUSIC_ISLE = registerHolder("music.isle");
	public static final Holder<SoundEvent> MUSIC_UNDER = registerHolder("music.under");
	public static final Holder<SoundEvent> MUSIC_HOME = registerHolder("music.home");

	private WoodlandSounds() {
	}

	/** Loads the class. */
	public static void init() {
	}

	private static SoundEvent register(final String name) {
		return registerHolder(name).value();
	}

	private static Holder<SoundEvent> registerHolder(final String name) {
		Identifier id = Woodland.id(name);
		return Registry.registerForHolder(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}
}
