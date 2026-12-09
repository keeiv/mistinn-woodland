package life.shizune.woodland.guest;

import java.util.Arrays;
import java.util.Locale;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** The valley's own music, as it can be played at home. The drummer hands on one piece a day; the last of them, the cottage's, everybody knows. */
public enum Piece {
	DAWN, DAY, EVENING, NIGHT, RAIN, SNOW, ISLE, UNDER, TITLE, HOME;

	/** Which piece the shell gramophone has on: none for nought, else counted from one. */
	private static final String ON = "homepiece";

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public Component title() {
		return Component.translatable("piece.woodland." + this.id());
	}

	private boolean known(final Ledger person) {
		return this == HOME || person.has("piece/" + this.id());
	}

	/** The next one the drummer would hand on, or none. */
	static @Nullable Piece next(final Ledger person) {
		return Arrays.stream(values()).filter(p -> !p.known(person)).findFirst().orElse(null);
	}

	/** What is on at home; null while the cottage has its own way. */
	public static @Nullable Piece on(final Ledger valley) {
		int on = valley.count(ON);
		return on < 1 || on > values().length ? null : values()[on - 1];
	}

	/** Puts on the next piece somebody knows, and after the last of them none. */
	public static void turn(final ServerPlayer player) {
		Ledger person = Valley.of(player);
		int at = Valley.of(player.level()).count(ON);
		do {
			at = (at + 1) % (values().length + 1);
		} while (at > 0 && !values()[at - 1].known(person));
		int next = at;
		Valley.change(player.level().getServer(), l -> l.with(ON, next));
		player.sendOverlayMessage(next == 0 ? Component.translatable("message.woodland.piece.none") : Component.translatable("message.woodland.piece", values()[next - 1].title()));
	}
}
