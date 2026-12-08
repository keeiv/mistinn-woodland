package life.shizune.woodland.guest;

import java.util.List;
import java.util.Map;
import life.shizune.woodland.garden.Hue;
import life.shizune.woodland.registry.Plants;
import life.shizune.woodland.registry.WoodlandItems;
import net.minecraft.world.item.Item;

/** What can be cooked on a tea stove. Those dishes that have to be found out come in bottles, like the furniture. */
public final class Kitchen {
	public static final List<Goods.Recipe> DISHES = List.of(
		dish("rice_ball", false, Map.of(crop("mist_rice"), 2)),
		dish("root_candy", false, Map.of(crop("honeyroot"), 2)),
		dish("bean_soup", false, Map.of(crop("dusk_bean"), 2, crop("honeyroot"), 1)),
		dish("pumpkin_bun", false, Map.of(crop("fist_pumpkin"), 1, crop("mist_rice"), 1)),
		dish("stick_bread", false, Map.of(crop("mist_rice"), 2, WoodlandItems.BRANCH, 1)),
		dish("mist_porridge", false, Map.of(crop("mist_rice"), 1, WoodlandItems.PINE_TEA, 1)),
		dish("birthday_cake", false, Map.of(crop("mist_rice"), 1, crop("honeyroot"), 1, crop("dusk_bean"), 1)),
		dish("bean_cake", true, Map.of(crop("dusk_bean"), 2, crop("mist_rice"), 1)),
		dish("tea_jelly", true, Map.of(WoodlandItems.PLUM_TEA, 1, crop("honeyroot"), 1)),
		dish("petal_biscuit", true, Map.of(crop("mist_rice"), 1, Plants.flower(Hue.PINK, "chimebell").asItem(), 1)),
		dish("walnut_mochi", true, Map.of(crop("mist_rice"), 2, WoodlandItems.SPECIES.get("moon_walnut"), 1)),
		dish("pumpkin_pot", true, Map.of(crop("fist_pumpkin"), 2, WoodlandItems.SPECIES.get("bow_mushroom"), 1)),
		dish("picnic_box", true, Map.of(WoodlandItems.DISHES.get("rice_ball"), 1, WoodlandItems.DISHES.get("pumpkin_bun"), 1, WoodlandItems.DISHES.get("root_candy"), 1)));

	private Kitchen() {
	}

	private static Goods.Recipe dish(final String id, final boolean found, final Map<Item, Integer> needs) {
		return new Goods.Recipe(WoodlandItems.DISHES.get(id), 1, needs, found);
	}

	private static Item crop(final String id) {
		return WoodlandItems.CROPS.get(id);
	}
}
