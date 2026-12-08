package life.shizune.woodland.client.screen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

/**
 * Breaks words into lines as Chinese and Japanese are set. The game's own way breaks anywhere between two such letters,
 * which leaves a full stop or a closing bracket alone at the start of a line.
 */
public final class Lines {
	/** Never first on a line. */
	private static final String CLOSING = "，。、；：？！」』）》〉…—ー・々ぁぃぅぇぉっゃゅょァィゥェォッャュョ,.;:?!)";
	/** Never last on a line. */
	private static final String OPENING = "「『（《〈(";
	/** From here on letters stand each on their own, with no spaces between words. */
	private static final char FULL_WIDTH = 0x2E80;

	private Lines() {
	}

	public static List<String> of(final Font font, final Component words, final int width) {
		return of(font, words.getString(), width);
	}

	public static List<String> of(final Font font, final String text, final int width) {
		List<String> lines = new ArrayList<>();
		int from = 0;
		while (from < text.length()) {
			int end = from + Math.max(1, font.plainSubstrByWidth(text.substring(from), width).length());
			if (end < text.length() && text.charAt(end) != ' ') {
				int at = end;
				while (at > from && !breaks(text, at)) {
					at--;
				}
				end = at > from ? at : end;
			}
			lines.add(text.substring(from, end));
			from = end;
			while (from < text.length() && text.charAt(from) == ' ') {
				from++;
			}
		}
		return lines;
	}

	/** Whether a line may end just before a letter. */
	private static boolean breaks(final String text, final int at) {
		char before = text.charAt(at - 1);
		char after = text.charAt(at);
		if (CLOSING.indexOf(after) >= 0 || OPENING.indexOf(before) >= 0) {
			return false;
		}
		return before == ' ' || before >= FULL_WIDTH || after >= FULL_WIDTH;
	}
}
