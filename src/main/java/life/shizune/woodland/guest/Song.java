package life.shizune.woodland.guest;

import java.util.Arrays;
import java.util.Locale;
import life.shizune.woodland.state.Ledger;
import org.jspecify.annotations.Nullable;

/** The little songs the flute knows, six notes each. Played on it, the valley listens. */
public enum Song {
	/** 招呼: whoever is near answers. */
	GREET("024320"),
	/** 喚雨: it begins to rain, or in winter to snow. */
	RAIN("432100"),
	/** 放晴: it stops. */
	CLEAR("012344"),
	/** 花開: everything planted round about is watered. */
	BLOOM("131424"),
	/** 微光: small lights for a while. */
	GLOW("404242"),
	/** 回家: one is in front of the cottage. */
	HOME("210012");

	/** Which pads, from nought to four. */
	public final String notes;

	Song(final String notes) {
		this.notes = notes;
	}

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	/** Whether somebody has learnt it. */
	public boolean known(final Ledger person) {
		return person.has("song/" + this.id());
	}

	/** The next one to learn, or none. */
	public static @Nullable Song next(final Ledger person) {
		return Arrays.stream(values()).filter(s -> !s.known(person)).findFirst().orElse(null);
	}
}
