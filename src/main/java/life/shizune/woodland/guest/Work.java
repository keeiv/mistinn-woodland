package life.shizune.woodland.guest;

import java.util.Locale;
import java.util.Map;
import life.shizune.woodland.registry.WoodlandItems;
import life.shizune.woodland.state.Ledger;
import life.shizune.woodland.world.Blueprint;
import life.shizune.woodland.world.Works;
import net.minecraft.world.item.Item;

/** What the valley builds together: everybody brings what they like, and when there is enough it stands there. */
public enum Work {
	/** A bridge over the stream. */
	BRIDGE(Map.of(WoodlandItems.BRANCH, 10, WoodlandItems.PEBBLE, 6)),
	/** Lamps along the paths. */
	LAMPS(Map.of(WoodlandItems.DRY_REED, 8, WoodlandItems.RIVER_CLAY, 8)),
	/** A bower over the fire's far side, hung with chimes. */
	BOWER(Map.of(WoodlandItems.BRANCH, 14, WoodlandItems.DRY_REED, 8, WoodlandItems.PEBBLE, 8));

	public final Map<Item, Integer> needs;

	Work(final Map<Item, Integer> needs) {
		this.needs = needs;
	}

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public boolean built(final Ledger valley) {
		return valley.has("work/" + this.id());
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
		};
	}
}
