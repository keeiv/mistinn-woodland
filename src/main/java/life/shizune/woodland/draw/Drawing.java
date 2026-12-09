package life.shizune.woodland.draw;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.regex.Pattern;
import life.shizune.woodland.Woodland;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** A pattern somebody drew: sixteen rows of sixteen colours, each one letter, and what they called it. */
public record Drawing(String cells, String title) {
	public static final int SIDE = 16;
	public static final int LONGEST = 24;
	/** The paint box. A letter in a drawing is a place in here, so colours are never moved about. */
	public static final int[] PAINTS = {
		0xFFEFE3C4, 0xFFFFFFFF, 0xFFB9B6A6, 0xFF6F7470, 0xFF22332F, 0xFF7B4B34, 0xFFC08A55, 0xFFF1C768,
		0xFFDE8A4A, 0xFFB5474B, 0xFFE7A3B0, 0xFF8C6BA8, 0xFF3F5F8C, 0xFF83B8C8, 0xFF3F7F63, 0xFF93BE6B
	};
	public static final Drawing BLANK = new Drawing("0".repeat(SIDE * SIDE), "");
	private static final Pattern CELLS = Pattern.compile("[0-9a-f]{" + SIDE * SIDE + "}");

	public static final Codec<Drawing> CODEC = RecordCodecBuilder.<Drawing>create(i -> i.group(
		Codec.STRING.fieldOf("cells").forGetter(Drawing::cells),
		Codec.STRING.optionalFieldOf("title", "").forGetter(Drawing::title)
	).apply(i, Drawing::new)).validate(d -> whole(d.cells) && d.title.length() <= LONGEST ? DataResult.success(d) : DataResult.error(() -> "Not a drawing"));
	private static final StreamCodec<ByteBuf, Drawing> SENT = StreamCodec.composite(
		ByteBufCodecs.stringUtf8(SIDE * SIDE), Drawing::cells,
		ByteBufCodecs.stringUtf8(LONGEST), Drawing::title,
		Drawing::new);
	/** Kept on a drawn cloth. */
	public static final DataComponentType<Drawing> TYPE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Woodland.id("drawing"),
		DataComponentType.<Drawing>builder().persistent(CODEC).networkSynchronized(SENT).build());

	/** Loads the class. */
	public static void init() {
	}

	/** Whether these are the cells of a whole drawing and nothing else. */
	public static boolean whole(final String cells) {
		return CELLS.matcher(cells).matches();
	}

	/** The colour of one cell. */
	public int paint(final int x, final int y) {
		return PAINTS[Character.digit(this.cells.charAt(y * SIDE + x), PAINTS.length)];
	}
}
