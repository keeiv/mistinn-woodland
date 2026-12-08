package life.shizune.woodland.guest;

import java.util.Locale;
import java.util.Map;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.state.Valley;
import life.shizune.woodland.world.Blueprint;
import life.shizune.woodland.world.Works;
import life.shizune.woodland.world.Zone;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

/** What the valley builds together: everybody brings what they like, and when there is enough it stands there. */
public enum Work {
	/** A bridge over the stream. */
	BRIDGE(Zone.CLEARING, Map.of(WoodlandItems.BRANCH, 10, WoodlandItems.PEBBLE, 6)),
	/** Lamps along the paths. */
	LAMPS(Zone.CLEARING, Map.of(WoodlandItems.DRY_REED, 8, WoodlandItems.RIVER_CLAY, 8)),
	/** A bower over the fire's far side, hung with chimes. */
	BOWER(Zone.CLEARING, Map.of(WoodlandItems.BRANCH, 14, WoodlandItems.DRY_REED, 8, WoodlandItems.PEBBLE, 8)),
	/** A well with a roof. */
	WELL(Zone.CLEARING, Map.of(WoodlandItems.PEBBLE, 20, WoodlandItems.BRANCH, 6)),
	/** A glass house for flowers. */
	GREENHOUSE(Zone.MEADOW, Map.of(WoodlandItems.RIVER_CLAY, 16, WoodlandItems.PEBBLE, 12, WoodlandItems.BRANCH, 10)),
	/** A tower to see the stars from; more of them fall near it. */
	LOOKOUT(Zone.MEADOW, Map.of(WoodlandItems.BRANCH, 30, WoodlandItems.DRY_REED, 10)),
	/** A footbath among the pines, which is good for the legs. */
	FOOTBATH(Zone.PINEWOOD, Map.of(WoodlandItems.PEBBLE, 24, WoodlandItems.RIVER_CLAY, 12, WoodlandItems.BRANCH, 8)),
	/** A small windmill in the orchard. */
	WINDMILL(Zone.ORCHARD, Map.of(WoodlandItems.BRANCH, 24, WoodlandItems.PEBBLE, 16, WoodlandItems.DRY_REED, 16)),
	/** A gate where the way comes in. */
	GATE(Zone.ORCHARD, Map.of(WoodlandItems.BRANCH, 20, WoodlandItems.PEBBLE, 8, WoodlandItems.DRY_REED, 8)),
	/** A boardwalk far out over the marsh. */
	PIER(Zone.MARSH, Map.of(WoodlandItems.BRANCH, 36, WoodlandItems.DRY_REED, 20, WoodlandItems.RIVER_CLAY, 8));

	/** The part of the valley it stands in. */
	private final Zone zone;

	public final Map<Item, Integer> needs;

	Work(final Zone zone, final Map<Item, Integer> needs) {
		this.zone = zone;
		this.needs = needs;
	}

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public boolean built(final Ledger valley) {
		return valley.has("work/" + this.id());
	}

	/** What is built next: the first that is missing in a part of the valley the bell reaches. */
	public static @Nullable Work next(final Ledger valley) {
		for (Work work : values()) {
			if (!work.built(valley) && work.zone.ordinal() < Valley.parts(valley)) {
				return work;
			}
		}
		return null;
	}

	/** Where the count of what has been brought is kept. */
	public String key(final Item item) {
		return "brought/" + this.id() + "/" + WoodlandItems.MATERIALS.indexOf(item);
	}

	public Blueprint plan() {
		return switch (this) {
			case BRIDGE -> Works.BRIDGE;
			case LAMPS -> Works.LAMPS;
			case BOWER -> Works.BOWER;
			case WELL -> Works.WELL;
			case GREENHOUSE -> Works.GREENHOUSE;
			case LOOKOUT -> Works.LOOKOUT;
			case FOOTBATH -> Works.FOOTBATH;
			case WINDMILL -> Works.WINDMILL;
			case GATE -> Works.GATE;
			case PIER -> Works.PIER;
		};
	}
}
