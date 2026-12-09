package life.shizune.woodland.home;

import java.util.Locale;
import life.shizune.woodland.garden.FlowerBlock;
import life.shizune.woodland.state.Ledger;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** What a piece of furniture is painted with. The colours come off flowers and leaves, and are kept in a paint box. */
public enum Paint implements StringRepresentable {
	PLAIN, WHITE, RED, YELLOW, ORANGE, PINK, PURPLE, BLUE, NIGHT, LEAF;

	/** What marks a colour that somebody's box has taken up. */
	public static final String KNOWN = "paint/";

	/** The colour that something growing gives, or none. */
	static @Nullable Paint of(final BlockState state) {
		if (state.getBlock() instanceof FlowerBlock flower) {
			return valueOf(flower.hue().name());
		}
		return state.is(BlockTags.LEAVES) ? LEAF : null;
	}

	/** The colour after this one, or before it, among plain wood and cloth and whatever the box holds. */
	Paint next(final Ledger person, final boolean back) {
		Paint next = this;
		do {
			next = values()[Math.floorMod(next.ordinal() + (back ? -1 : 1), values().length)];
		} while (next != PLAIN && !person.has(KNOWN + next.id()));
		return next;
	}

	String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	@Override
	public String getSerializedName() {
		return this.id();
	}
}
